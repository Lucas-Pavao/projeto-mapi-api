package com.projeto.mapi.service.simulacao.impl;

import com.projeto.mapi.dto.AlagamentoPontoDTO;
import com.projeto.mapi.dto.SimulacaoDTO;
import com.projeto.mapi.dto.StationAccumulationDTO;
import com.projeto.mapi.exception.InvalidRequestException;
import com.projeto.mapi.exception.ResourceNotFoundException;
import com.projeto.mapi.model.FloodPoint;
import com.projeto.mapi.repository.FloodPointRepository;
import com.projeto.mapi.repository.analise.SimulacaoRepository;
import com.projeto.mapi.service.alagamento.FloodForecastMapper;
import com.projeto.mapi.service.alagamento.FloodForecastService;
import com.projeto.mapi.service.alerta.AlertaCycleService;
import com.projeto.mapi.service.simulacao.SimulacaoService;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Reprodução de eventos reais no mapa (ADR 0034). Cada passo avança 10 min no dia passado e avalia todos os pontos ativos
 * pelo mesmo alerta único do ciclo ({@link AlertaCycleService#entradaAlertaUnico} e {@link FloodForecastService#simulate}),
 * com a IA de verdade e o instante simulado. Nada é gravado: o estado fica em memória e o mapa lê por
 * {@code GET /api/admin/simulacao}. Uma sessão por vez; iniciar outra para a anterior.
 *
 * <p>Catálogo por regras já escritas antes (nenhum número novo): relato da Defesa Civil a até 2 km do ponto no dia e dias
 * de controle com 15 a 40 mm medidos, série completa do dia e sem relato a até 2 km
 * ({@code docs/PRE-REGISTRO-CALIBRACAO-INVERSA.md}); mais os 5 eventos da reprise de 17/11 (ALERTA-E4).
 */
@Service
@Slf4j
public class SimulacaoServiceImpl implements SimulacaoService {

    static final ZoneId RECIFE = ZoneId.of("America/Recife");
    static final double RAIO_RELATO_M = 2000.0;
    static final double CONTROLE_MIN_MM = 15.0;
    static final double CONTROLE_MAX_MM = 40.0;
    static final Duration PASSO = Duration.ofMinutes(10);
    static final Duration MARGEM = Duration.ofHours(3);
    static final Duration JANELA_MAX = Duration.ofHours(36);
    static final Duration CATALOGO_TTL = Duration.ofMinutes(10);
    static final Instant INICIO_DA_SERIE = Instant.parse("2012-01-01T03:00:00Z");
    static final int MAX_SEM_RELATO = 200;
    static final int MAX_MARCOS = 2000;
    static final DateTimeFormatter BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /** Os 5 eventos da reprise de 17/11 (projeto-mapi-ai/data/reprise/events.json; docs/extratos/reprise-eventos.md). */
    static final List<SimulacaoDTO.Evento> REPRISE = List.of(
            reprise("2022-05-28", "2022-05-28T02:00:00Z", "2022-05-28T08:20:00Z"),
            reprise("forte1-20260206", "2026-02-06T00:30:00Z", "2026-02-06T06:30:00Z"),
            reprise("forte3-20260423", "2026-04-23T18:10:00Z", "2026-04-24T03:10:00Z"),
            reprise("moderada-20260804", "2026-08-03T23:40:00Z", "2026-08-04T05:40:00Z"),
            reprise("forte2-20260906", "2026-09-06T03:20:00Z", "2026-09-06T10:40:00Z"));

    private final SimulacaoRepository repo;
    private final FloodPointRepository points;
    private final AlertaCycleService cycle;
    private final FloodForecastService flood;
    private final Clock clock;
    private final ScheduledExecutorService exec = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "simulacao");
        t.setDaemon(true);
        return t;
    });

    private volatile Sessao sessao;
    private volatile List<SimulacaoDTO.Evento> catalogo;
    private volatile Instant catalogoEm;

    public SimulacaoServiceImpl(SimulacaoRepository repo, FloodPointRepository points, AlertaCycleService cycle,
                                FloodForecastService flood, Clock clock) {
        this.repo = repo;
        this.points = points;
        this.cycle = cycle;
        this.flood = flood;
        this.clock = clock;
    }

    private static SimulacaoDTO.Evento reprise(String id, String inicio, String fim) {
        Instant a = Instant.parse(inicio);
        return new SimulacaoDTO.Evento(id, "REPRISE", a.atZone(RECIFE).toLocalDate(), a, Instant.parse(fim), null, List.of(),
                "reprise de 17/11 (ALERTA-E4)", "evento usado na reprise do alerta de 17/11; fora de qualquer validação (regra 1)");
    }

    // ------------------------------------------------------------------ catálogo

    @Override
    public synchronized List<SimulacaoDTO.Evento> eventos() {
        Instant now = clock.instant();
        if (catalogo != null && catalogoEm != null && Duration.between(catalogoEm, now).compareTo(CATALOGO_TTL) < 0) return catalogo;
        catalogo = montarCatalogo(repo.relatosPorDia(RAIO_RELATO_M), repo.chuvaDiaria(INICIO_DA_SERIE, now));
        catalogoEm = now;
        return catalogo;
    }

    static List<SimulacaoDTO.Evento> montarCatalogo(List<SimulacaoRepository.RelatoDia> relatos, List<SimulacaoRepository.ChuvaDia> chuva) {
        Map<LocalDate, Map<String, SimulacaoRepository.ChuvaDia>> chuvaPorDia = new TreeMap<>();
        for (SimulacaoRepository.ChuvaDia c : chuva) chuvaPorDia.computeIfAbsent(c.dia(), k -> new LinkedHashMap<>()).put(c.slug(), c);
        Map<LocalDate, List<SimulacaoRepository.RelatoDia>> relatoPorDia = relatos.stream()
                .collect(Collectors.groupingBy(SimulacaoRepository.RelatoDia::dia, TreeMap::new, Collectors.toList()));
        List<SimulacaoDTO.Evento> com = new ArrayList<>();
        for (Map.Entry<LocalDate, List<SimulacaoRepository.RelatoDia>> e : relatoPorDia.entrySet()) {
            Map<String, SimulacaoRepository.ChuvaDia> cd = chuvaPorDia.getOrDefault(e.getKey(), Map.of());
            List<SimulacaoDTO.PontoEvento> ps = e.getValue().stream().map(r -> new SimulacaoDTO.PontoEvento(r.slug(), r.nome(),
                    cd.containsKey(r.slug()) ? round1(cd.get(r.slug()).mm()) : null, r.relatos(), Math.round(r.maisPertoM()) * 1.0)).toList();
            com.add(evento("relato-" + e.getKey(), "COM_RELATO", e.getKey(), ps, "Defesa Civil do Recife (CKAN), relato a até 2 km",
                    "dia de calibração: já foi olhado; nunca valida"));
        }
        List<SimulacaoDTO.Evento> sem = new ArrayList<>();
        for (Map.Entry<LocalDate, Map<String, SimulacaoRepository.ChuvaDia>> e : chuvaPorDia.entrySet()) {
            Set<String> comRelato = relatoPorDia.getOrDefault(e.getKey(), List.of()).stream()
                    .map(SimulacaoRepository.RelatoDia::slug).collect(Collectors.toSet());
            List<SimulacaoDTO.PontoEvento> ps = e.getValue().values().stream()
                    .filter(c -> c.mmCompleto() != null && c.mmCompleto() >= CONTROLE_MIN_MM && c.mmCompleto() <= CONTROLE_MAX_MM)
                    .filter(c -> !comRelato.contains(c.slug()))
                    .map(c -> new SimulacaoDTO.PontoEvento(c.slug(), null, round1(c.mmCompleto()), 0, null)).toList();
            if (!ps.isEmpty()) sem.add(evento("sem-relato-" + e.getKey(), "SEM_RELATO", e.getKey(), ps,
                    "regra dos controles negativos: 15 a 40 mm medidos, série completa, sem relato a até 2 km",
                    "sem registro não quer dizer que a rua não alagou"));
        }
        sem.sort(Comparator.comparing((SimulacaoDTO.Evento ev) -> ev.chuvaMaxDiaMm() == null ? 0 : ev.chuvaMaxDiaMm()).reversed());
        List<SimulacaoDTO.Evento> out = new ArrayList<>(com);
        out.addAll(sem.subList(0, Math.min(MAX_SEM_RELATO, sem.size())));
        out.addAll(REPRISE);
        return out;
    }

    private static SimulacaoDTO.Evento evento(String id, String tipo, LocalDate dia, List<SimulacaoDTO.PontoEvento> ps,
                                              String origem, String nota) {
        Double max = ps.stream().map(SimulacaoDTO.PontoEvento::chuvaDiaMm).filter(v -> v != null).max(Double::compare).orElse(null);
        Instant a = dia.atStartOfDay(RECIFE).toInstant();
        return new SimulacaoDTO.Evento(id, tipo, dia, a, a.plus(Duration.ofDays(1)), max, ps, origem, nota);
    }

    private static Double round1(Double v) {
        return v == null ? null : Math.round(v * 10.0) / 10.0;
    }

    // ------------------------------------------------------------------ sessão

    @Override
    public synchronized SimulacaoDTO.Estado iniciar(SimulacaoDTO.Pedido pedido) {
        if (pedido == null) throw new InvalidRequestException("pedido vazio: informe eventoId ou inicio e fim");
        Instant agora = clock.instant();
        String id;
        String tipo;
        Instant inicio;
        Instant fim;
        if (pedido.eventoId() != null && !pedido.eventoId().isBlank()) {
            SimulacaoDTO.Evento ev = eventos().stream().filter(e -> e.id().equals(pedido.eventoId())).findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException("evento não está no catálogo: " + pedido.eventoId()));
            id = ev.id();
            tipo = ev.tipo();
            if ("REPRISE".equals(ev.tipo())) {
                inicio = ev.inicio();
                fim = ev.fim();
            } else {
                Instant[] j = repo.janelaDeChuva(ev.pontos().stream().map(SimulacaoDTO.PontoEvento::slug).toList(), ev.inicio(), ev.fim());
                inicio = j[0] == null ? ev.inicio() : j[0].minus(MARGEM);
                fim = j[1] == null ? ev.fim() : j[1].plus(MARGEM);
                if (Duration.between(inicio, fim).compareTo(JANELA_MAX) > 0) fim = inicio.plus(JANELA_MAX);
            }
        } else {
            if (pedido.inicio() == null || pedido.fim() == null) throw new InvalidRequestException("informe eventoId ou inicio e fim");
            inicio = pedido.inicio();
            fim = pedido.fim();
            if (!fim.isAfter(inicio)) throw new InvalidRequestException("fim precisa ser depois do início");
            if (Duration.between(inicio, fim).compareTo(JANELA_MAX) > 0) throw new InvalidRequestException("janela maior que 36 h");
            if (fim.isAfter(agora.minus(Duration.ofHours(1)))) throw new InvalidRequestException("a reprodução é de um período passado (fim até 1 h atrás)");
            id = "janela-" + inicio;
            tipo = "JANELA";
        }
        int passoSeg = pedido.passoSegundos() == null ? 2 : Math.max(1, Math.min(30, pedido.passoSegundos()));
        pararSessao();
        Instant t0 = teto(inicio);
        int passos = (int) (Duration.between(t0, fim).toMinutes() / PASSO.toMinutes()) + 1;
        Sessao s = new Sessao(id, tipo, t0, fim, passos, passoSeg);
        sessao = s;
        s.futuro = exec.scheduleWithFixedDelay(() -> passo(s), 0, passoSeg, TimeUnit.SECONDS);
        log.info("Simulação iniciada: {} ({}), {} a {}, {} passos, {} s por passo", id, tipo, t0, fim, passos, passoSeg);
        return s.estado();
    }

    @Override
    public synchronized SimulacaoDTO.Estado parar() {
        pararSessao();
        return vazio();
    }

    @Override
    public SimulacaoDTO.Estado estado() {
        Sessao s = sessao;
        return s == null ? vazio() : s.estado();
    }

    private void pararSessao() {
        Sessao s = sessao;
        if (s != null && s.futuro != null) s.futuro.cancel(false);
        sessao = null;
    }

    private static SimulacaoDTO.Estado vazio() {
        return new SimulacaoDTO.Estado(false, "PARADA", null, null, null, null, null, 0, 0, 0, null, List.of(), List.of(), List.of(), null);
    }

    static Instant teto(Instant t) {
        long s = t.getEpochSecond(), p = PASSO.getSeconds(), r = Math.floorMod(s, p);
        return r == 0 ? Instant.ofEpochSecond(s) : Instant.ofEpochSecond(s - r + p);
    }

    /** Um passo de 10 min no tempo simulado. Erro de um ponto vira SEM_DADO dele, nunca derruba a sessão. */
    void passo(Sessao s) {
        if (s != sessao) return;
        try {
            if (s.t.isAfter(s.fim)) {
                s.situacao = "TERMINADA";
                if (s.futuro != null) s.futuro.cancel(false);
                return;
            }
            List<AlagamentoPontoDTO> ps = new ArrayList<>();
            for (FloodPoint p : points.findByActiveTrue()) {
                AlagamentoPontoDTO d;
                try {
                    d = flood.simulate(p, cycle.entradaAlertaUnico(p, s.t), s.t);
                } catch (Exception e) {
                    log.warn("Simulação do ponto {} em {}: {}", p.getSlug(), s.t, e.toString());
                    d = FloodForecastMapper.unavailable(new FloodForecastMapper.PointContext(p.getId(), p.getSlug(), p.getName(),
                            null, null, null, null, s.t, true), "PREVISAO_INDISPONIVEL");
                }
                ps.add(d);
                if (s.marcos.size() < MAX_MARCOS) s.marcos.add(new SimulacaoDTO.Marco(s.t, d.slug(), d.level(), d.hNowCm(), d.rainLastHourMm()));
            }
            List<StationAccumulationDTO> sensores = repo.sensoresEm(s.t);
            s.pontos = ps;
            s.sensores = sensores;
            s.agora = s.t;
            s.passo++;
            s.t = s.t.plus(PASSO);
            if (s.t.isAfter(s.fim)) {
                s.situacao = "TERMINADA";
                if (s.futuro != null) s.futuro.cancel(false);
            }
        } catch (Exception e) {
            log.error("Simulação {} parou com erro: {}", s.id, e.toString());
            s.situacao = "ERRO";
            s.erro = e.toString();
            if (s.futuro != null) s.futuro.cancel(false);
        }
    }

    @PreDestroy
    void desligar() {
        exec.shutdownNow();
    }

    /** Sessão em memória: o que o mapa lê. */
    static final class Sessao {
        final String id;
        final String tipo;
        final Instant inicio;
        final Instant fim;
        final int passos;
        final int passoSegundos;
        final List<SimulacaoDTO.Marco> marcos = java.util.Collections.synchronizedList(new ArrayList<>());
        volatile Instant t;
        volatile Instant agora;
        volatile int passo;
        volatile String situacao = "RODANDO";
        volatile String erro;
        volatile List<AlagamentoPontoDTO> pontos = List.of();
        volatile List<StationAccumulationDTO> sensores = List.of();
        volatile ScheduledFuture<?> futuro;

        Sessao(String id, String tipo, Instant inicio, Instant fim, int passos, int passoSegundos) {
            this.id = id;
            this.tipo = tipo;
            this.inicio = inicio;
            this.fim = fim;
            this.passos = passos;
            this.passoSegundos = passoSegundos;
            this.t = inicio;
        }

        SimulacaoDTO.Estado estado() {
            Instant ref = agora == null ? inicio : agora;
            String aviso = "SIMULAÇÃO com chuva real de " + ref.atZone(RECIFE).toLocalDate().format(BR)
                    + ": não é agora. Nada é gravado nem entra na validação.";
            List<SimulacaoDTO.Marco> ms;
            synchronized (marcos) {
                ms = List.copyOf(marcos);
            }
            return new SimulacaoDTO.Estado(true, situacao, id, tipo, inicio, fim, agora, passo, passos, passoSegundos, erro,
                    pontos, sensores, ms, aviso);
        }
    }
}
