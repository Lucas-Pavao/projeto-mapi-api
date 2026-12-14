package com.projeto.mapi.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Tabela de 5 anos da chuva por ponto (onda 21; {@code docs/sistema/EVENTOS-DE-CHUVA.md}, seção "Tabela de 5 anos").
 * Seção não pedida = {@code null}. Cada linha leva o slug do ponto. Ordem dos campos = ordem das colunas do CSV.
 */
@Schema(description = "Tabela de 5 anos da chuva do ponto: cobertura, classes, transições, eventos, acumulado, "
        + "próximas 4 h, dias e sazonalidade")
public record RainTableDTO(Manifest manifest, List<CoberturaRow> cobertura, List<ClasseRow> classes,
                           List<TransicaoRow> transicoes, List<RainTableEventDTO> eventos,
                           List<AcumuladoRow> acumulado, List<Proximas4hRow> proximas4h, List<DiasRow> dias,
                           List<SazonalidadeRow> sazonalidade) {

    @Schema(description = "datasetId = SHA-256 do CSV da seção pedida ou, com secao=tudo, do texto que junta os CSVs "
            + "de todas as seções na ordem fixa, cada um precedido de '# <secao>'")
    public record Manifest(String datasetId, String kind, String methodVersion, String codeVersion, List<String> slugs,
                           Instant periodFrom, Instant periodTo, String timezone, String displayTimezone, String source,
                           String pointRule, String tenMinuteMethod, Map<String, Object> params, List<String> sections,
                           Map<String, String> sectionDatasetIds, List<String> rules, List<String> limitations,
                           String circularityWarning) {}

    @Schema(description = "Uma linha por estação usada; horas válidas e anos válidos se repetem por ponto")
    public record CoberturaRow(String floodPointSlug, long nominalHours, long validHours, double validFraction,
                               double validYears, String stationId, Double stationPct) {}

    public record ClasseRow(String floodPointSlug, String classe, Double fromMm, Double toMm, long hours,
                            double hoursPerYear, long episodes, double episodesPerYear, Double durationMeanH,
                            Double durationMedianH, Double durationP90H, Double durationCv, Double mmHMean,
                            Double mmHP90, Double max10Mean, Double max10P90) {}

    @Schema(description = "Linha 'de' → coluna 'para'; só entre horas válidas consecutivas")
    public record TransicaoRow(String floodPointSlug, String de, String para, long count, Double probability) {}

    @Schema(description = "Eventos que chegam a X mm, fração que chega a Y e horas entre passar X e passar Y")
    public record AcumuladoRow(String floodPointSlug, double xMm, double yMm, long events, double eventsPerYear,
                               long reachY, Double fractionReachY, Double hoursToYP25, Double hoursToYMedian,
                               Double hoursToYP75) {}

    @Schema(description = "Chuva das 4 h seguintes nas horas válidas de dentro de evento, por faixa do acumulado do evento")
    public record Proximas4hRow(String floodPointSlug, String band, double fromMm, Double toMm, long hours,
                                double hoursPerYear, Double p50Mm, Double p90Mm, long hoursWithoutValidNext4h) {}

    @Schema(description = "Por ano local: dias locais com hora forte, com a R60 em janela móvel (60 min em passos de "
            + "10 min ≥ c3) e com soma de 24 h ≥ Y terminando no dia")
    public record DiasRow(String floodPointSlug, int year, long validHours, long daysWithStrongHour,
                          long daysWithR60Moving, long daysWith24hAtLeastY, double yMm) {}

    @Schema(description = "Horas de chuva média ou forte por mês local")
    public record SazonalidadeRow(String floodPointSlug, int month, long validHours, long hoursMedium, long hoursStrong,
                                  Double fractionMediumOrStrong, Double hoursMediumOrStrongPerYear) {}
}
