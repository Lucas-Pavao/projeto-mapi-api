package com.projeto.mapi.service.alerta;

import com.projeto.mapi.repository.alerta.AlertaRepository;

import java.util.List;
import java.util.UUID;

/** Ciclo do alerta por ponto (ADR 0026). */
public interface AlertaCycleService {

    record CycleSummary(UUID cycleId, int points, double bucketMsTotal, List<AlertaRepository.State> states) {}

    /** Avalia todos os pontos ativos no instante do relógio injetado. */
    CycleSummary run(String origin);

    /**
     * Entradas do alerta único do ponto no instante {@code asOf}, pela mesma regra do ciclo (série de 10 min contínua desde
     * a última lacuna, terreno, maré do horizonte e limpeza), sem gravar nada (reprodução de evento real, ADR 0034).
     * Sem o filtro do controle de qualidade ao vivo: um dia passado já passou pela checagem da PED.
     */
    default com.projeto.mapi.service.alagamento.FloodForecastService.Input entradaAlertaUnico(
            com.projeto.mapi.model.FloodPoint p, java.time.Instant asOf) {
        throw new UnsupportedOperationException("reprodução não implementada");
    }
}
