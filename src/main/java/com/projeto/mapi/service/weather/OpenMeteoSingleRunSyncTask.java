package com.projeto.mapi.service.weather;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Dispara uma volta da carga das rodadas avulsas do ECMWF IFS 9 km a cada hora (ADR 0048). A volta roda no taskExecutor
 * (leva até ~1 h, com pausa entre as requisições) para não prender o agendador; volta em andamento não é repetida.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class OpenMeteoSingleRunSyncTask {

    private final OpenMeteoModelService service;

    @Value("${app.open-meteo-single-runs.enabled:true}")
    private boolean enabled;

    @Scheduled(fixedRateString = "${app.open-meteo-single-runs.fixed-rate-ms:3600000}",
            initialDelayString = "${app.open-meteo-single-runs.initial-delay-ms:240000}")
    public void collect() {
        if (!enabled) return;
        try {
            service.collectSingleRunsAsync();
        } catch (Exception e) {
            log.warn("Falha ao disparar as rodadas avulsas do Open-Meteo: {}", e.getMessage());
        }
    }
}
