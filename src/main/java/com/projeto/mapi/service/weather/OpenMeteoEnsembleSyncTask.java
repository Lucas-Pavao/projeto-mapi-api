package com.projeto.mapi.service.weather;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Grava os ensembles do Open-Meteo a cada 3 h (as rodadas saem de 6 em 6 h; a resposta repetida é descartada). */
@Component
@RequiredArgsConstructor
@Slf4j
public class OpenMeteoEnsembleSyncTask {

    private final OpenMeteoEnsembleService service;

    @Value("${app.open-meteo-ensemble.enabled:true}")
    private boolean enabled;

    @Scheduled(fixedRateString = "${app.open-meteo-ensemble.fixed-rate-ms:10800000}",
            initialDelayString = "${app.open-meteo-ensemble.initial-delay-ms:300000}")
    public void collect() {
        if (!enabled) return;
        MDC.put("requestId", "om-ensemble-" + UUID.randomUUID().toString().substring(0, 8));
        try {
            int n = service.collectLive();
            log.debug("Ensembles do Open-Meteo: {} hora(s) nova(s)", n);
        } catch (Exception e) {
            log.warn("Falha na coleta dos ensembles do Open-Meteo: {}", e.getMessage());
        } finally {
            MDC.remove("requestId");
        }
    }
}
