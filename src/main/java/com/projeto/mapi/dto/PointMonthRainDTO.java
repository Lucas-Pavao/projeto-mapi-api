package com.projeto.mapi.dto;

import java.time.Instant;

/**
 * Chuva do mês até agora no ponto e normal do mês da APAC (apresentação de 08/12/2026, bloco A). Mês local (America/Recife).
 * Série da estação mais próxima (ADR 0037). {@code monthToDateMm} é nulo se algum dia do mês até agora não tem nenhuma hora com
 * valor (ausente nunca vira zero); horas sem valor isoladas ficam visíveis em {@code hoursWithValue} de {@code hoursExpected}.
 * A normal é da microrregião (APAC), não de um posto; não entra em alerta nenhum.
 */
public record PointMonthRainDTO(
        String slug,
        String month,
        Instant monthStartUtc,
        Instant hourEndUtc,
        Double monthToDateMm,
        int hoursWithValue,
        int hoursExpected,
        int daysWithoutValue,
        Double normalMm,
        String normalRegion,
        String normalSource,
        String rule,
        String attribution) {

    public static final String RULE = "soma da chuva horária do ponto pela estação válida mais próxima a até 5 km (ADR 0037), "
            + "do início do mês local até a última hora fechada; nula se algum dia não tem nenhuma hora com valor";
    public static final String NORMAL_SOURCE = "APAC, normal mensal da microrregião (gerador de mapas acumulados; transcrita da "
            + "tabela; período das normais não informado)";
}
