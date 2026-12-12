package com.projeto.mapi.service.weather;

import java.time.Instant;
import java.util.List;

/**
 * Open-Meteo Ensemble API: chuva horária de todos os membros de um modelo, resumida por hora. Sempre em UTC; resposta
 * fora de UTC é recusada (ADR 0001). A API não guarda rodadas passadas: só serve para gravar ao vivo.
 */
public interface OpenMeteoEnsembleClient {

    /**
     * Resumo dos membros numa hora (a precipitação é a soma da hora que termina no carimbo). Membro sem valor fica fora
     * da conta; hora sem nenhum membro não gera resumo.
     */
    record HourStats(Instant hourEndUtc, int nMembers, double meanMm, double p10Mm, double p50Mm, double p90Mm,
                     double maxMm, double fracGe1, double fracGe5, double fracGe10) {}

    record Batch(String rawHash, Double gridLat, Double gridLon, List<HourStats> hours) {}

    Batch fetch(double lat, double lon, String model, int forecastDays);
}
