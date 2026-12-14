package com.projeto.mapi.service.analise.impl;

import com.projeto.mapi.config.IngestionProperties;
import com.projeto.mapi.dto.RainEventDTO;
import com.projeto.mapi.dto.RainTableDTO;
import com.projeto.mapi.dto.RainTableEventDTO;
import com.projeto.mapi.exception.InvalidRequestException;
import com.projeto.mapi.exception.ResourceNotFoundException;
import com.projeto.mapi.model.FloodPoint;
import com.projeto.mapi.repository.FloodPointRepository;
import com.projeto.mapi.repository.analise.PointRain10MinRepository;
import com.projeto.mapi.repository.analise.PointRainRepository;
import com.projeto.mapi.service.alerta.PointRain10MinComposer;
import com.projeto.mapi.service.analise.RainEventCsv;
import com.projeto.mapi.service.analise.RainEventDetector;
import com.projeto.mapi.service.analise.RainEventDetector.DetectedEvent;
import com.projeto.mapi.service.analise.RainEventParams;
import com.projeto.mapi.service.analise.RainEventService;
import com.projeto.mapi.service.analise.RainTableCalculator;
import com.projeto.mapi.service.analise.RainTableCalculator.Hour;
import com.projeto.mapi.service.analise.RainTableCalculator.Step;
import com.projeto.mapi.service.analise.RainTableParams;
import com.projeto.mapi.service.analise.RainTableParams.Section;
import com.projeto.mapi.service.analise.RainTableService;
import com.projeto.mapi.service.ingestion.Hashing;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tabela de 5 anos (onda 21). Lê a série horária do ponto (point_rain_hourly_mp ou point_rain_hourly, ADRs 0022 e 0037)
 * e a série de 10 min do {@link PointRain10MinComposer} com o mesmo método; os eventos vêm do {@link RainEventDetector}
 * com as mesmas margens da tabela de eventos, e as colunas antigas da seção "eventos" vêm do próprio
 * {@link RainEventService}. Os números saem do {@link RainTableCalculator} (puro). Não grava nada.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class RainTableServiceImpl implements RainTableService {

    private static final Duration HOUR = Duration.ofHours(1);
    private static final int ANTECEDENT_MAX_H = 72;          // mesma margem da tabela de eventos (RainEventServiceImpl)
    private static final Duration MAX_WINDOW = Duration.ofDays(7 * 366);
    /** Raio da série de 10 min: 5 km da regra + 6 km da vizinhança do pico isolado (como a exportação de 10 min). */
    private static final double TEN_MIN_MAX_KM = 11.0;

    static final List<String> RULES = List.of(
            "Hora rotulada pelo fim do intervalo (t-1h, t], UTC; hora sem valor = inválida, nunca zero.",
            "Série do ponto: point_rain_hourly_mp (CEMADEN_PED_MP, estação válida mais próxima, ADR 0037) ou "
                    + "point_rain_hourly (CEMADEN_PED, maior valor, ADR 0022). Sem o QC da onda 20 (ADRs 0041 a 0047), "
                    + "que só existe no projeto-mapi-ai (opção B do ADR 0041).",
            "Série de 10 min: PointRain10MinComposer com o mesmo método da série horária (MAIS_PROXIMA ou MAXIMO), raio, "
                    + "checagem do mês e pico isolado da série de 10 min do alerta.",
            "Por ano = contagem ÷ anos válidos (horas válidas ÷ 8 766). Dia local (America/Recife) = dia do fim da hora.",
            "Classe da hora: SECO < c1 ≤ FRACA < c2 ≤ MEDIA < c3 ≤ FORTE (classCutsMm). Episódio = horas seguidas "
                    + "válidas na mesma classe; transição só entre horas válidas consecutivas.",
            "Eventos: RainEventDetector (ADR 0017) com dryGapHours e minEventMm; hora molhada = valor > 0. Margem da "
                    + "série igual à da tabela de eventos (72 h + dryGapHours antes, dryGapHours depois).",
            "acumulado: acumulado do evento até cada hora (hora inválida soma 0); eventos que chegam a X; fração que "
                    + "chega a Y; horas entre a hora que passa X e a que passa Y (P25, mediana, P75).",
            "proximas4h: nas horas válidas de dentro de evento, soma de t+1 a t+4 só quando as 4 são válidas (versão "
                    + "estrita); as horas com alguma das 4 sem valor saem e são contadas em hoursWithoutValidNext4h. Por "
                    + "faixa do acumulado do evento até t.",
            "dias: por ano local, dias com alguma hora ≥ c3, dias com a R60 em janela móvel (6 passos de 10 min seguidos, "
                    + "todos com valor, somando ≥ c3) e dias com alguma soma de 24 h (horas válidas) ≥ Y.",
            "sazonalidade: horas MEDIA e FORTE por mês local; por ano = fração × horas nominais do mês.",
            "eventos: max60minMovelMm = maior soma de 6 passos seguidos de 10 min (todos com valor) com fim no evento; "
                    + "max10minMm = maior passo; classeInicio, horasAtePico e mmAntesDoPico pela série horária.");

    static final String CIRCULARITY = "Sem coluna de rótulo nesta rota. Y (padrão 80 mm) é descritivo: saiu de olhar os "
            + "dias de alagamento de Ibura (onda 21). Nenhum parâmetro desta rota pode ser ajustado olhando ocorrências.";

    private final FloodPointRepository floodPointRepository;
    private final PointRainRepository pointRain;
    private final PointRain10MinRepository tenMin;
    private final RainEventService rainEventService;
    private final IngestionProperties ingestionProps;

    /** Série de um ponto: horas (com margem), passos de 10 min e eventos detectados. */
    record PointSeries(String slug, List<Hour> hours, List<Step> steps, List<DetectedEvent> events,
                       Instant windowFirst, Instant windowLast) {

        List<Hour> windowHours() {
            return hours.stream().filter(h -> !h.end().isBefore(windowFirst) && !h.end().isAfter(windowLast)).toList();
        }
    }

    @Override
    public TableResult table(RainTableParams p) {
        validate(p);
        List<FloodPoint> points = points(p.slug());
        Section s = p.section();
        boolean all = s == Section.TUDO;
        List<RainTableDTO.CoberturaRow> cob = all || s == Section.COBERTURA ? new ArrayList<>() : null;
        List<RainTableDTO.ClasseRow> cls = all || s == Section.CLASSES ? new ArrayList<>() : null;
        List<RainTableDTO.TransicaoRow> tr = all || s == Section.TRANSICOES ? new ArrayList<>() : null;
        List<RainTableDTO.AcumuladoRow> acu = all || s == Section.ACUMULADO ? new ArrayList<>() : null;
        List<RainTableDTO.Proximas4hRow> nx = all || s == Section.PROXIMAS4H ? new ArrayList<>() : null;
        List<RainTableDTO.DiasRow> dias = all || s == Section.DIAS ? new ArrayList<>() : null;
        List<RainTableDTO.SazonalidadeRow> saz = all || s == Section.SAZONALIDADE ? new ArrayList<>() : null;
        List<RainTableEventDTO> evs = all || s == Section.EVENTOS ? new ArrayList<>() : null;
        boolean needSteps = evs != null || cls != null || dias != null;

        Map<String, PointSeries> bySlug = new LinkedHashMap<>();
        for (FloodPoint pt : points) {
            PointSeries ps = series(p, pt, needSteps);
            bySlug.put(pt.getSlug(), ps);
            String slug = pt.getSlug();
            List<Hour> w = ps.windowHours();
            double years = w.stream().filter(h -> h.mm() != null).count() / RainTableCalculator.HOURS_PER_YEAR;
            List<DetectedEvent> inWindow = ps.events().stream()
                    .filter(e -> e.endUtc().isAfter(p.from()) && e.startUtc().isBefore(p.to())).toList();
            if (cob != null) {
                var c = RainTableCalculator.coverage(w);
                if (c.stationPct().isEmpty()) {
                    cob.add(new RainTableDTO.CoberturaRow(slug, c.nominalHours(), c.validHours(), c.validFraction(),
                            c.validYears(), null, null));
                }
                c.stationPct().forEach((st, pct) -> cob.add(new RainTableDTO.CoberturaRow(slug, c.nominalHours(),
                        c.validHours(), c.validFraction(), c.validYears(), st, pct)));
            }
            if (cls != null) {
                for (var r : RainTableCalculator.classes(w, p.cuts())) {
                    cls.add(new RainTableDTO.ClasseRow(slug, r.classe(), r.fromMm(), r.toMm(), r.hours(), r.hoursPerYear(),
                            r.episodes(), r.episodesPerYear(), r.durationMeanH(), r.durationMedianH(), r.durationP90H(),
                            r.durationCv(), r.mmHMean(), r.mmHP90(), r.max10Mean(), r.max10P90()));
                }
            }
            if (tr != null) {
                for (var r : RainTableCalculator.transitions(w, p.cuts())) {
                    tr.add(new RainTableDTO.TransicaoRow(slug, r.from(), r.to(), r.count(), r.probability()));
                }
            }
            if (acu != null && years > 0) {
                for (var r : RainTableCalculator.accumulated(ps.hours(), inWindow, p.xs(), p.y(), years)) {
                    acu.add(new RainTableDTO.AcumuladoRow(slug, r.xMm(), r.yMm(), r.events(), r.eventsPerYear(), r.reachY(),
                            r.fractionReachY(), r.hoursToYP25(), r.hoursToYMedian(), r.hoursToYP75()));
                }
            }
            if (nx != null && years > 0) {
                for (var r : RainTableCalculator.next4h(ps.hours(), inWindow, RainTableParams.NEXT4H_BANDS, years)) {
                    nx.add(new RainTableDTO.Proximas4hRow(slug, r.band(), r.fromMm(), r.toMm(), r.hours(),
                            r.hoursPerYear(), r.p50Mm(), r.p90Mm(), r.hoursWithoutValidNext4h()));
                }
            }
            if (dias != null) {
                List<Step> wSteps = ps.steps().stream().filter(st -> st.end().isAfter(ps.windowFirst().minus(HOUR))
                        && !st.end().isAfter(ps.windowLast())).toList();
                for (var r : RainTableCalculator.days(w, wSteps, p.cuts(), p.y())) {
                    dias.add(new RainTableDTO.DiasRow(slug, r.year(), r.validHours(), r.daysWithStrongHour(),
                            r.daysWithR60Moving(), r.daysWith24hAtLeastY(), p.y()));
                }
            }
            if (saz != null) {
                for (var r : RainTableCalculator.seasonality(w, p.cuts())) {
                    saz.add(new RainTableDTO.SazonalidadeRow(slug, r.month(), r.validHours(), r.hoursMedium(),
                            r.hoursStrong(), r.fractionMediumOrStrong(), r.hoursMediumOrStrongPerYear()));
                }
            }
        }
        if (evs != null) {
            for (RainEventDTO e : rainEventService.events(p.eventParams()).table().events()) {
                PointSeries ps = bySlug.get(e.floodPointSlug());
                DetectedEvent d = ps == null ? null : ps.events().stream()
                        .filter(x -> x.startUtc().equals(e.startUtc())).findFirst().orElse(null);
                var x = d == null ? null : RainTableCalculator.eventExtra(ps.hours(), ps.steps(), d, p.cuts());
                evs.add(RainTableEventDTO.of(e, x == null ? null : x.max60minMovelMm(), x == null ? null : x.max10minMm(),
                        x == null ? null : x.classeInicio(), x == null ? null : x.horasAtePico(),
                        x == null ? null : x.mmAntesDoPico()));
            }
        }

        Map<Section, String> csvs = new LinkedHashMap<>();
        put(csvs, Section.COBERTURA, RainTableDTO.CoberturaRow.class, cob);
        put(csvs, Section.CLASSES, RainTableDTO.ClasseRow.class, cls);
        put(csvs, Section.TRANSICOES, RainTableDTO.TransicaoRow.class, tr);
        put(csvs, Section.EVENTOS, RainTableEventDTO.class, evs);
        put(csvs, Section.ACUMULADO, RainTableDTO.AcumuladoRow.class, acu);
        put(csvs, Section.PROXIMAS4H, RainTableDTO.Proximas4hRow.class, nx);
        put(csvs, Section.DIAS, RainTableDTO.DiasRow.class, dias);
        put(csvs, Section.SAZONALIDADE, RainTableDTO.SazonalidadeRow.class, saz);
        String csv = all ? joined(csvs) : csvs.get(s);
        Map<String, String> ids = new LinkedHashMap<>();
        csvs.forEach((k, v) -> ids.put(k.label(), Hashing.sha256(v)));
        String datasetId = Hashing.sha256(csv);
        log.info("tabela-chuva: {} ponto(s), seção {}, fonte {}", points.size(), s.label(), p.source());
        var manifest = new RainTableDTO.Manifest(datasetId, "RAIN_TABLE", RainTableParams.METHOD_VERSION,
                ingestionProps.getCodeVersion(), points.stream().map(FloodPoint::getSlug).toList(), p.from(), p.to(), "UTC",
                "America/Recife", p.source().name(), p.source().pointRule(), metodo(p.source()).name(), p.manifestMap(),
                csvs.keySet().stream().map(Section::label).toList(), ids, RULES, limitations(), CIRCULARITY);
        var dto = new RainTableDTO(manifest, cob, cls, tr, evs, acu, nx, dias, saz);
        return new TableResult(dto, all ? null : csv);
    }

    private static <T extends Record> void put(Map<Section, String> out, Section s, Class<T> type, List<T> rows) {
        if (rows != null) out.put(s, RainEventCsv.write(type, rows));
    }

    private static String joined(Map<Section, String> csvs) {
        StringBuilder sb = new StringBuilder();
        csvs.forEach((k, v) -> sb.append("# ").append(k.label()).append('\n').append(v));
        return sb.toString();
    }

    private static List<String> limitations() {
        return List.of(
                "O QC da onda 20 (ADRs 0041 a 0047: acumulado travado, intervalo longo, duplicada, limite físico, vizinho "
                        + "incoerente, entupimento) não entra nesta série. A conciliação com a série do projeto-mapi-ai "
                        + "está em docs/estudos/chuva-acumulada/CONCILIACAO-TABELA.md.",
                "A série de 10 min escolhe a estação passo a passo; a horária escolhe por hora. O máximo de 10 min e a "
                        + "janela móvel de 60 min podem misturar estações dentro da mesma hora.",
                "DADOS DA REDE OBSERVACIONAL DO CEMADEN/MCTIC.");
    }

    // ------------------------------------------------------------------------------------------------ série

    static PointRain10MinComposer.Metodo metodo(RainEventParams.RainSource s) {
        return s == RainEventParams.RainSource.CEMADEN_PED_MP ? PointRain10MinComposer.Metodo.MAIS_PROXIMA
                : PointRain10MinComposer.Metodo.MAXIMO;
    }

    PointSeries series(RainTableParams p, FloodPoint pt, boolean withSteps) {
        Instant windowFirst = p.from().truncatedTo(ChronoUnit.HOURS).plus(HOUR);
        Instant windowLast = ceilHour(p.to());
        Instant seriesFirst = windowFirst.minus(Duration.ofHours(ANTECEDENT_MAX_H + p.dryGapHours()));
        Instant seriesLast = windowLast.plus(Duration.ofHours(p.dryGapHours()));
        List<Step> steps = withSteps ? steps(pt, seriesFirst.minus(HOUR), seriesLast, metodo(p.source())) : List.of();
        Map<Instant, Double> max10 = new HashMap<>();
        for (Step st : steps) {
            if (st.mm() == null) continue;
            Instant h = hourEnd(st.end());
            max10.merge(h, st.mm(), Math::max);
        }
        Map<Instant, PointRainRepository.StoredHour> stored = new HashMap<>();
        for (var h : pointRain.pointHours(pt.getId(), p.source().pointRule(), seriesFirst, seriesLast)) {
            stored.put(h.hourEndUtc(), h);
        }
        List<Hour> hours = new ArrayList<>();
        List<RainEventDetector.HourSample> samples = new ArrayList<>();
        for (Instant h = seriesFirst; !h.isAfter(seriesLast); h = h.plus(HOUR)) {
            var r = stored.get(h);
            Double v = r == null ? null : r.value();
            hours.add(new Hour(h, v, v == null ? null : max10.get(h), r == null ? null : r.stationId()));
            samples.add(new RainEventDetector.HourSample(h, v, v == null ? 0 : 1, 1, List.of()));
        }
        List<DetectedEvent> events = RainEventDetector.detect(samples,
                new RainEventDetector.Rules(p.dryGapHours(), p.minEventMm(), RainEventParams.DEFAULT_CAPACITY_MM_H));
        return new PointSeries(pt.getSlug(), hours, steps, events, windowFirst, windowLast);
    }

    /** Passos de 10 min com fim em (from, to], mês a mês (como a exportação de 10 min). */
    List<Step> steps(FloodPoint pt, Instant from, Instant to, PointRain10MinComposer.Metodo metodo) {
        List<Step> out = new ArrayList<>();
        Instant a = from;
        while (a.isBefore(to)) {
            Instant b = a.atOffset(ZoneOffset.UTC).plusMonths(1).withDayOfMonth(1).toLocalDate().atStartOfDay()
                    .toInstant(ZoneOffset.UTC);
            if (b.isAfter(to)) b = to;
            // margem de 1 h depois do mês: o bloco longo que termina depois de b e começa antes também cobre os passos
            // até b (sem ela, os passos do fim do mês perdiam parte do bloco; onda 21, conciliação com o banco)
            var blocks = tenMin.blocks(pt.getId(), a, b.plus(HOUR), TEN_MIN_MAX_KM, false);
            var month = tenMin.monthStatus(blocks.stream().map(PointRain10MinRepository.Block::canonicalId).distinct()
                    .toList(), a, b);
            for (var s : PointRain10MinComposer.compose(blocks, month, a, b, PointRain10MinComposer.LiveFilter.NONE,
                    metodo).slots()) {
                out.add(new Step(s.end(), s.mm()));
            }
            a = b;
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ apoio

    private void validate(RainTableParams p) {
        if (p.from() == null || p.to() == null || !p.from().isBefore(p.to()))
            throw new InvalidRequestException("from < to");
        if (Duration.between(p.from(), p.to()).compareTo(MAX_WINDOW) > 0)
            throw new InvalidRequestException("janela máxima de 7 anos");
        if (!p.source().composite())
            throw new InvalidRequestException("a tabela só existe para a série do ponto: source=CEMADEN_PED_MP ou CEMADEN_PED");
        if (p.dryGapHours() < 1 || p.dryGapHours() > 72) throw new InvalidRequestException("dryGapHours entre 1 e 72");
        if (p.minEventMm() < 0 || p.minEventMm() > 100) throw new InvalidRequestException("minEventMm entre 0 e 100");
        try {
            RainTableCalculator.checkCuts(p.cuts());
        } catch (IllegalArgumentException ex) {
            throw new InvalidRequestException(ex.getMessage());
        }
        if (p.xs().isEmpty() || p.xs().stream().anyMatch(x -> x <= 0)) throw new InvalidRequestException("acumulados X > 0");
        if (p.y() <= 0) throw new InvalidRequestException("alvo Y > 0");
        if ("csv".equalsIgnoreCase(p.format()) && p.section() == Section.TUDO)
            throw new InvalidRequestException("format=csv exige uma seção só (secao diferente de tudo)");
    }

    private List<FloodPoint> points(String slug) {
        if ("all".equals(slug)) {
            return floodPointRepository.findAll().stream().sorted(Comparator.comparing(FloodPoint::getSlug)).toList();
        }
        return List.of(floodPointRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Ponto não encontrado: " + slug)));
    }

    static Instant ceilHour(Instant t) {
        Instant f = t.truncatedTo(ChronoUnit.HOURS);
        return f.equals(t) ? f : f.plus(HOUR);
    }

    static Instant hourEnd(Instant ts) {
        return ceilHour(ts);
    }
}
