package com.projeto.mapi.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

/**
 * Evento da tabela de 5 anos (onda 21, seção "eventos" de {@code /api/analise/eventos-chuva/tabela}): as colunas de
 * {@link RainEventDTO} na mesma ordem, SEM a coluna de rótulo ({@code ckanOccurrenceSameDay} continua só na tabela de
 * eventos), mais cinco colunas novas no fim. Ordem dos campos = ordem das colunas do CSV.
 */
@Schema(description = "Evento de chuva da tabela de 5 anos; sem coluna de rótulo")
public record RainTableEventDTO(
        String floodPointSlug,
        String eventId,
        String source,
        Instant startUtc,
        Instant endUtc,
        String startLocal,
        String endLocal,
        Integer durationMin,
        Double dryHoursBefore,
        Double totalMm,
        Double meanIntensityMmH,
        Double maxHourlyMmH,
        Double max15minMmH,
        String type,
        Integer peakOffsetMin,
        Integer expectedReadings,
        Integer receivedReadings,
        Boolean hasGap,
        Boolean truncated,
        List<String> provenanceRunIds,
        String stationId,
        Double stationDistanceM,
        String rainOrigin,
        Double tideMaxM,
        Double tideMeanM,
        Integer hoursTideAboveSill,
        Double tideRangeDayM,
        String tideRegime,
        String riverStationId,
        Double riverStationDistanceM,
        Double riverLevelMaxM,
        Boolean riverAboveAlert,
        Double soilMoistureBefore,
        Double antecedentRain24h,
        Double antecedentRain72h,
        Double terrainContributingAreaM2,
        Double terrainSlope,
        Double terrainStreetElevationM,
        Integer month,
        String season,
        Double estimatedInflowMm,
        Double excessOverCapacityMm,
        Integer hoursAboveCapacity,
        @Schema(description = "Maior soma móvel de 60 min (passos de 10 min) no evento, pela série de 10 min do PointRain10MinComposer") Double max60minMovelMm,
        @Schema(description = "Maior passo de 10 min no evento, mesma série") Double max10minMm,
        @Schema(description = "Classe da primeira hora do evento pelos cortes da tabela (SECO, FRACA, MEDIA, FORTE)") String classeInicio,
        @Schema(description = "Horas da primeira hora do evento até a hora de pico") Integer horasAtePico,
        @Schema(description = "Chuva do evento antes da hora de pico (mm)") Double mmAntesDoPico) {

    /** Copia as colunas do evento da tabela de eventos (sem o rótulo) e acrescenta as novas. */
    public static RainTableEventDTO of(RainEventDTO e, Double max60minMovelMm, Double max10minMm, String classeInicio,
                                       Integer horasAtePico, Double mmAntesDoPico) {
        return new RainTableEventDTO(e.floodPointSlug(), e.eventId(), e.source(), e.startUtc(), e.endUtc(), e.startLocal(), e.endLocal(), e.durationMin(), e.dryHoursBefore(), e.totalMm(), e.meanIntensityMmH(), e.maxHourlyMmH(), e.max15minMmH(), e.type(), e.peakOffsetMin(), e.expectedReadings(), e.receivedReadings(), e.hasGap(), e.truncated(), e.provenanceRunIds(), e.stationId(), e.stationDistanceM(), e.rainOrigin(), e.tideMaxM(), e.tideMeanM(), e.hoursTideAboveSill(), e.tideRangeDayM(), e.tideRegime(), e.riverStationId(), e.riverStationDistanceM(), e.riverLevelMaxM(), e.riverAboveAlert(), e.soilMoistureBefore(), e.antecedentRain24h(), e.antecedentRain72h(), e.terrainContributingAreaM2(), e.terrainSlope(), e.terrainStreetElevationM(), e.month(), e.season(), e.estimatedInflowMm(), e.excessOverCapacityMm(), e.hoursAboveCapacity(),
                max60minMovelMm, max10minMm, classeInicio, horasAtePico, mmAntesDoPico);
    }
}
