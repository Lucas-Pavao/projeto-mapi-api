package com.projeto.mapi.service.analise;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Parâmetros da tabela de 5 anos (onda 21). Todos entram no manifesto. Cortes das classes, intervalo seco e mínimo do
 * evento seguem o ADR 0017; X e Y são descritivos (o Y = 80 mm saiu de olhar os dias de alagamento: não é decisão).
 */
public record RainTableParams(String slug, Instant from, Instant to, RainEventParams.RainSource source, int dryGapHours,
                              double minEventMm, double[] cuts, List<Double> xs, double y, Section section,
                              String format) {

    public static final String METHOD_VERSION = "tabela-chuva-v1";
    public static final double[] DEFAULT_CUTS = {0.2, 5.03, 25.15};      // ADR 0017: 0,2 mm; 0,1 e 0,5 × 50,3 mm/h
    public static final List<Double> DEFAULT_XS = List.of(20.0, 30.0, 40.0, 50.0, 60.0);
    public static final double DEFAULT_Y = 80.0;
    public static final List<Double> NEXT4H_BANDS = List.of(0.0, 10.0, 30.0, 60.0);   // faixas da fase 0 (onda 21)

    /** Seções, na ordem fixa em que entram no datasetId de {@code TUDO}. */
    public enum Section {
        COBERTURA, CLASSES, TRANSICOES, EVENTOS, ACUMULADO, PROXIMAS4H, DIAS, SAZONALIDADE, TUDO;

        public static Section parse(String s) {
            return valueOf(s.trim().toUpperCase(Locale.ROOT));
        }

        public String label() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** Parâmetros dos eventos do ADR 0017 (detector e tabela de eventos que já existem). */
    public RainEventParams eventParams() {
        return new RainEventParams(slug, from, to, source, dryGapHours, minEventMm,
                RainEventClassifier.Classification.IDF, RainEventParams.DEFAULT_IDF_THRESHOLD_MM_H,
                RainEventParams.DEFAULT_CAPACITY_MM_H, RainEventParams.DEFAULT_RUNOFF_COEFFICIENT, null,
                RainEventParams.DEFAULT_SPRING_RANGE_M);
    }

    public Map<String, Object> manifestMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("methodVersion", METHOD_VERSION);
        m.put("slug", slug);
        m.put("source", source.name());
        m.put("dryGapHours", dryGapHours);
        m.put("minEventMm", minEventMm);
        m.put("classCutsMm", List.of(cuts[0], cuts[1], cuts[2]));
        m.put("accumulatedXsMm", xs);
        m.put("targetYMm", y);
        m.put("next4hBandsMm", NEXT4H_BANDS);
        m.put("section", section.label());
        return m;
    }
}
