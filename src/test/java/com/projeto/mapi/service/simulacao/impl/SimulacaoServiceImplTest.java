package com.projeto.mapi.service.simulacao.impl;

import com.projeto.mapi.dto.AlagamentoPontoDTO;
import com.projeto.mapi.dto.SimulacaoDTO;
import com.projeto.mapi.exception.InvalidRequestException;
import com.projeto.mapi.exception.ResourceNotFoundException;
import com.projeto.mapi.model.FloodPoint;
import com.projeto.mapi.repository.FloodPointRepository;
import com.projeto.mapi.repository.analise.SimulacaoRepository;
import com.projeto.mapi.repository.analise.SimulacaoRepository.ChuvaDia;
import com.projeto.mapi.repository.analise.SimulacaoRepository.RelatoDia;
import com.projeto.mapi.service.alagamento.FloodForecastMapper;
import com.projeto.mapi.service.alagamento.FloodForecastService;
import com.projeto.mapi.service.alerta.AlertaCycleService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Reprodução de eventos reais (ADR 0034): catálogo pelas regras já escritas, pedido validado e sessão sem gravação. */
class SimulacaoServiceImplTest {

    private static final LocalDate D1 = LocalDate.of(2023, 5, 24);
    private static final LocalDate D2 = LocalDate.of(2023, 6, 10);
    private static final Instant AGORA = Instant.parse("2026-11-28T12:00:00Z");

    private final SimulacaoRepository repo = mock(SimulacaoRepository.class);
    private final FloodPointRepository points = mock(FloodPointRepository.class);
    private final AlertaCycleService cycle = mock(AlertaCycleService.class);
    private final FloodForecastService flood = mock(FloodForecastService.class);
    private final SimulacaoServiceImpl service = new SimulacaoServiceImpl(repo, points, cycle, flood, Clock.fixed(AGORA, ZoneOffset.UTC));

    @AfterEach
    void fim() {
        service.parar();
        service.desligar();
    }

    @Test
    void catalogoComRelatoSemRelatoEReprise() {
        List<RelatoDia> relatos = List.of(new RelatoDia("CIN_UFPE", "CIn - UFPE", D1, 2, 850.4));
        List<ChuvaDia> chuva = List.of(
                new ChuvaDia("CIN_UFPE", D1, 33.0, 33.0),                  // dia com relato: não é controle
                new ChuvaDia("MASCARENHAS_IMBIRIBEIRA", D1, 22.0, 22.0),   // mesmo dia, outro ponto sem relato: controle
                new ChuvaDia("CIN_UFPE", D2, 41.0, 41.0),                  // acima de 40 mm: fora
                new ChuvaDia("AV_RECIFE_IBURA", D2, 18.0, null),           // série incompleta: fora
                new ChuvaDia("AGAMENON_DERBY", D2, 15.0, 15.0));           // na borda: entra
        List<SimulacaoDTO.Evento> ev = SimulacaoServiceImpl.montarCatalogo(relatos, chuva);
        SimulacaoDTO.Evento com = ev.get(0);
        assertThat(com.tipo()).isEqualTo("COM_RELATO");
        assertThat(com.id()).isEqualTo("relato-2023-05-24");
        assertThat(com.pontos()).singleElement().satisfies(p -> {
            assertThat(p.relatos()).isEqualTo(2);
            assertThat(p.chuvaDiaMm()).isEqualTo(33.0);
            assertThat(p.relatoMaisPertoM()).isEqualTo(850.0);
        });
        List<SimulacaoDTO.Evento> sem = ev.stream().filter(e -> e.tipo().equals("SEM_RELATO")).toList();
        assertThat(sem).extracting(SimulacaoDTO.Evento::id).containsExactly("sem-relato-2023-05-24", "sem-relato-2023-06-10");
        assertThat(sem.get(0).pontos()).extracting(SimulacaoDTO.PontoEvento::slug).containsExactly("MASCARENHAS_IMBIRIBEIRA");
        assertThat(sem.get(1).pontos()).extracting(SimulacaoDTO.PontoEvento::slug).containsExactly("AGAMENON_DERBY");
        assertThat(ev.stream().filter(e -> e.tipo().equals("REPRISE"))).hasSize(5);
    }

    @Test
    void pedidoInvalidoNaoComeca() {
        assertThatThrownBy(() -> service.iniciar(new SimulacaoDTO.Pedido(null, null, null, null))).isInstanceOf(InvalidRequestException.class);
        Instant a = Instant.parse("2023-05-24T03:00:00Z");
        assertThatThrownBy(() -> service.iniciar(new SimulacaoDTO.Pedido(null, a, a.minusSeconds(60), 2)))
                .hasMessageContaining("depois do início");
        assertThatThrownBy(() -> service.iniciar(new SimulacaoDTO.Pedido(null, a, a.plusSeconds(37 * 3600), 2)))
                .hasMessageContaining("36 h");
        assertThatThrownBy(() -> service.iniciar(new SimulacaoDTO.Pedido(null, AGORA.minusSeconds(600), AGORA, 2)))
                .hasMessageContaining("período passado");
        when(repo.relatosPorDia(anyDouble())).thenReturn(List.of());
        when(repo.chuvaDiaria(any(), any())).thenReturn(List.of());
        assertThatThrownBy(() -> service.iniciar(new SimulacaoDTO.Pedido("relato-1999-01-01", null, null, 2)))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThat(service.estado().ativa()).isFalse();
    }

    @Test
    void sessaoAvancaDezMinutosPorPassoENaoGrava() throws Exception {
        FloodPoint cin = FloodPoint.builder().id(3L).slug("CIN_UFPE").name("CIn - UFPE").latitude(-8.05).longitude(-34.95).active(true).build();
        when(points.findByActiveTrue()).thenReturn(List.of(cin));
        FloodForecastService.Input in = new FloodForecastService.Input(List.of(1.0), null, "OK", 6.0, "261160603G", 3.6, 5.0, 10.0);
        when(cycle.entradaAlertaUnico(any(), any())).thenReturn(in);
        when(flood.simulate(any(), any(), any())).thenAnswer(inv -> FloodForecastMapper.unavailable(
                new FloodForecastMapper.PointContext(3L, "CIN_UFPE", "CIn - UFPE", null, null, null, 6.0, inv.getArgument(2), true),
                "CHUVA_AUSENTE"));
        when(repo.sensoresEm(any())).thenReturn(List.of());
        Instant a = Instant.parse("2023-05-24T03:05:00Z");
        SimulacaoDTO.Estado e0 = service.iniciar(new SimulacaoDTO.Pedido(null, a, a.plusSeconds(25 * 60), 1));
        assertThat(e0.ativa()).isTrue();
        assertThat(e0.inicio()).isEqualTo(Instant.parse("2023-05-24T03:10:00Z"));   // alinhado ao passo de 10 min
        assertThat(e0.passos()).isEqualTo(3);                                        // 03:10, 03:20, 03:30
        SimulacaoDTO.Estado e = e0;
        for (int i = 0; i < 100 && !"TERMINADA".equals(e.situacao()); i++) {
            Thread.sleep(100);
            e = service.estado();
        }
        assertThat(e.situacao()).isEqualTo("TERMINADA");
        assertThat(e.passo()).isEqualTo(3);
        assertThat(e.agoraSimulado()).isEqualTo(Instant.parse("2023-05-24T03:30:00Z"));
        assertThat(e.linhaDoTempo()).extracting(SimulacaoDTO.Marco::t).containsExactly(
                Instant.parse("2023-05-24T03:10:00Z"), Instant.parse("2023-05-24T03:20:00Z"), Instant.parse("2023-05-24T03:30:00Z"));
        assertThat(e.pontos()).singleElement().extracting(AlagamentoPontoDTO::evaluatedAt).isEqualTo(Instant.parse("2023-05-24T03:30:00Z"));
        assertThat(e.aviso()).contains("SIMULAÇÃO com chuva real de 24/05/2023");
        verify(flood, never()).evaluate(any(), any(), any(), any());
        assertThat(service.parar().ativa()).isFalse();
    }
}
