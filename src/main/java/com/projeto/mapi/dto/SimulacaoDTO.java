package com.projeto.mapi.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Reprodução de eventos reais no mapa (ADR 0034). Nada aqui é previsão de agora nem entra na validação. */
public final class SimulacaoDTO {

    private SimulacaoDTO() {}

    @Schema(description = "Um dia real do catálogo: com relato da Defesa Civil a até 2 km de um ponto, sem relato (15 a 40 mm "
            + "medidos, série completa) ou da reprise de 17/11")
    public record Evento(String id, @Schema(allowableValues = {"COM_RELATO", "SEM_RELATO", "REPRISE"}) String tipo,
                         LocalDate dia, Instant inicio, Instant fim, Double chuvaMaxDiaMm, List<PontoEvento> pontos,
                         String origem, String nota) {}

    public record PontoEvento(String slug, String nome, Double chuvaDiaMm, Integer relatos, Double relatoMaisPertoM) {}

    @Schema(description = "Pedido: um evento do catálogo (eventoId) ou uma janela livre (inicio e fim, UTC, até 36 h)")
    public record Pedido(String eventoId, Instant inicio, Instant fim,
                         @Schema(description = "Segundos de relógio por passo de 10 min (1 a 30; padrão 2)") Integer passoSegundos) {}

    public record Marco(Instant t, String slug, String level, Double hNowCm, Double chuva1hMm) {}

    @Schema(description = "Estado da reprodução. pontos e sensores têm o mesmo formato de /api/alagamento/pontos e da camada "
            + "de chuva medida, no instante simulado (agoraSimulado)")
    public record Estado(boolean ativa, @Schema(allowableValues = {"PARADA", "RODANDO", "TERMINADA", "ERRO"}) String situacao,
                         String eventoId, String tipo, Instant inicio, Instant fim, Instant agoraSimulado, int passo, int passos,
                         int passoSegundos, String erro, List<AlagamentoPontoDTO> pontos, List<StationAccumulationDTO> sensores,
                         List<Marco> linhaDoTempo, String aviso) {}
}
