package com.projeto.mapi.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Alerta de alagamento por regressão de um ponto (GET /api/alagamento/pontos, SSE {@code flood-forecast}).
 * Nível: ALERTA (lâmina provável q50 chega a 15 cm), ATENCAO (só a pessimista q95), SEM_ALERTA, SEM_DADO (com motivo;
 * nunca vira SEM_ALERTA). Experimental: nenhum modelo treinado com rótulo de alagamento; balde não calibrado.
 */
public record AlagamentoPontoDTO(
        long floodPointId,
        String slug,
        String name,
        String level,
        Integer worstHorizonHours,
        String reason,
        String reasonText,
        Double hNowCm,
        Double rainLastHourMm,
        List<Horizon> horizons,
        Explanation explanation,
        String rainStation,
        String rainStationName,
        Double rainStationDistanceKm,
        Double latestReadingAgeMinutes,
        Map<String, String> modelVersions,
        List<String> sources,
        List<String> missingInputs,
        String codeVersion,
        Instant issuedAt,
        Instant evaluatedAt,
        boolean experimental,
        boolean shadow,
        String rule,
        String attribution) {

    public static final String ATTRIBUTION = "DADOS DA REDE OBSERVACIONAL DO CEMADEN/MCTIC";

    /**
     * Um prazo. sheetQ50Cm é a lâmina do cenário provável com a capacidade máxima da faixa (decide o ALERTA) e sheetQ95Cm a do
     * pessimista com a mínima (decide a ATENÇÃO); as outras duas pontas vêm em sheetQ50CmQmin e sheetQ95CmQmax (onda 16, 4.1).
     * peak10*: pico de 10 min previsto (rain_v1p), limitado ao acumulado; nulo sem o modelo do pico.
     */
    public record Horizon(int hours, String level, Double rainQ50Mm, Double rainQ95Mm, Double sheetQ50Cm, Double sheetQ95Cm,
                          Instant validUntil, Double sheetQ50CmQmin, Double sheetQ95CmQmax, Double peak10Q50Mm, Double peak10Q95Mm) {}

    /** Por que este nível, em linguagem física. */
    public record Explanation(String servedScenario, Integer servedHorizonHours, List<ShapItem> shapTop3,
                              Double counterfactualMm, String counterfactualText, Sensitivity sensitivity,
                              List<Step> decomposition, Double capacityM3H, Factors factors, Capacity capacity,
                              String servedCapacity, String profileMethod, Double shapBaseMm, Double shapPredictionMm,
                              Tornado tornado) {}

    /**
     * Tornado do balde (onda 16, Fase 8.5): lâmina em 1 h com cada parâmetro a -20% e a +20%, um por vez, na chuva que levaria a
     * lâmina a 15 cm (rain1hMm). Barras ordenadas pela amplitude; heaviest nulo quando nenhum parâmetro muda a lâmina.
     */
    public record Tornado(Integer deltaPct, Double rain1hMm, Double centralCm, String heaviest, String text, List<TornadoBar> bars) {}

    /** Uma barra do tornado: lâmina com o parâmetro a -20% e a +20%. */
    public record TornadoBar(String parameter, String label, Double minus20Cm, Double plus20Cm, Double swingCm) {}

    /** Capacidade efetiva da galeria como faixa (onda 16, 4.1): base (ESIG ou projeto), Q em m³/s e i equivalente em mm/h. */
    public record Capacity(String base, Double qMinM3s, Double qMaxM3s, Double iEqMinMmH, Double iEqMaxMmH, Double kappa) {}

    /** Fatores por ponto do alerta único (ADR 0030): maré e limpeza, com a contribuição de cada um. */
    public record Factors(Refluxo refluxo, Limpeza limpeza, Canal canal, Captacao captacao) {
        public Factors(Refluxo refluxo, Limpeza limpeza) {
            this(refluxo, limpeza, null, null);
        }
    }

    /**
     * Canal ao lado do ponto (Fase 13, regra D; docs/PRE-REGISTRO-FISICA-CANAIS.md). status: OK, DESLIGADO, NAO_SE_APLICA ou
     * SEM_DADO. overflowCm: transbordo do canal acima da rua, por cenário (q50 com a capacidade central, q95 com a
     * pessimista) e horizonte ("1", "3", "6"). Cotas no MDT.
     */
    public record Canal(String mode, String status, boolean appliedToLevel, String reason, String text, String canal,
                        String comporta, Double capacityCentralM3s, Double capacityPessimistM3s, Double levelNowMdtM,
                        Double bankMdtM, Double streetMdtM, Double overflowNowCm, Map<String, Map<String, Double>> overflowCm,
                        Double bombaM3s, Double bombaPessimistM3s, Integer nBombas, String bombaFonte) {}

    /** Área que chega ao ponto por qualquer via, menos a captação das bocas de lobo a montante (Fase 13, regra A). */
    public record Captacao(String areaRegra, String status, boolean appliedToLevel, String reason, String text, Double areaM2,
                           Double areaViaCitadaM2, Integer upstreamInlets) {}

    /**
     * Refluxo de maré. status: OK, DESLIGADO, NAO_SE_APLICA (sem saída cadastrada) ou SEM_DADO (maré ausente).
     * deltaSheetCm: lâmina com maré menos sem maré, por cenário (q50, q95) e horizonte ("1", "3", "6").
     */
    public record Refluxo(String mode, String status, boolean appliedToLevel, String reason, String text, Double sillNrM,
                          Double tideNowNrM, Double tideMaxHorizonNrM, Double reductionNowPct, List<TidePeriod> periods,
                          Double servedDeltaCm, Map<String, Map<String, Double>> deltaSheetCm, BiasScenario biasScenario) {}

    /** Trecho do horizonte em que a maré reduz a saída da galeria. */
    public record TidePeriod(Instant from, Instant to, Double meanReductionPct, Double maxReductionPct) {}

    /** Cenário de viés do MDT (MDT − RN = −0,369 m): só sensibilidade, nunca decide o nível. */
    public record BiasScenario(Double mdtBiasM, Double sillNrM, String level, Integer worstHorizonHours,
                               Map<String, Map<String, Double>> sheetCm) {}

    /** Limpeza (Central 156). status: OK, DESLIGADO ou SEM_DADO. probHcrit: P(lâmina ≥ 15 cm) da mistura livre/entupida. */
    public record Limpeza(String mode, String status, boolean appliedToLevel, String reason, String text, String regime,
                          Double daysSinceCleaning, Double pClogged, Double fClogged, String mixtureLevel,
                          Map<String, Map<String, Double>> sheetCloggedCm, Map<String, Map<String, Double>> probHcrit) {}

    /** Uma entrada do rain_v1 que pesou na chuva prevista: texto físico e contribuição em mm. */
    public record ShapItem(String text, Double contributionMm) {}

    public record Sensitivity(Double minCm, Double maxCm, boolean levelChanges, String heaviestParameter, String text) {}

    /** Um passo de 10 min do balde: medido (antes de agora) ou previsto (depois). */
    public record Step(Instant t, int minutesFromNow, String kind, Double rainMm, Double inflowM3H, Double outflowM3H,
                       Double volumeM3, Double sheetCm, Double tideNrM, Double outflowFactor) {}
}
