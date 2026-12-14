package com.projeto.mapi.service.analise;

import com.projeto.mapi.service.analise.RainEventDetector.DetectedEvent;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Tabela de 5 anos da chuva do ponto (onda 21, {@code docs/sistema/EVENTOS-DE-CHUVA.md}, seção "Tabela de 5 anos").
 * Lógica pura, sem framework: entra a série horária contígua do ponto (com o máximo de 10 min de cada hora), a série de
 * 10 min e os eventos do {@link RainEventDetector}; saem as seções. A mesma classe serve o acumulado ao vivo
 * ({@link #currentEvent}), para não haver uma segunda implementação.
 *
 * <p>Convenções (as mesmas da fase 0 da onda 21, {@code projeto-mapi-ai/analysis/chuva-acumulada}):
 * <ul>
 *   <li>Hora rotulada pelo fim, UTC; hora sem valor = inválida, nunca zero. Dia local (America/Recife) = dia local do
 *       fim da hora.</li>
 *   <li>Por ano = contagem ÷ anos válidos (horas válidas ÷ 8 766).</li>
 *   <li>Classe da hora pelos cortes {@code [seco, media, forte]}: seco &lt; cortes[0] ≤ fraca &lt; cortes[1] ≤ média
 *       &lt; cortes[2] ≤ forte.</li>
 *   <li>Episódio = horas seguidas válidas na mesma classe. Transição só entre horas válidas consecutivas.</li>
 *   <li>Quantis com interpolação linear (a mesma do pandas e do {@link RainEventSummarizer}).</li>
 * </ul>
 */
public final class RainTableCalculator {

    public static final double HOURS_PER_YEAR = 8766.0;
    public static final List<String> CLASSES = List.of("SECO", "FRACA", "MEDIA", "FORTE");
    static final ZoneId RECIFE = ZoneId.of("America/Recife");

    private RainTableCalculator() {
    }

    /** Hora do ponto. {@code mm} nulo = inválida. {@code max10Mm}: maior passo de 10 min da hora (nulo se nenhum). */
    public record Hour(Instant end, Double mm, Double max10Mm, String stationId) {
        boolean valid() { return mm != null; }
    }

    /** Passo de 10 min com fim em {@code end}; {@code mm} nulo = sem estação válida. */
    public record Step(Instant end, Double mm) {}

    // ------------------------------------------------------------------------------------------------ linhas de saída

    public record Cobertura(long nominalHours, long validHours, double validFraction, double validYears,
                            Map<String, Double> stationPct) {}

    public record ClassRow(String classe, Double fromMm, Double toMm, long hours, double hoursPerYear, long episodes,
                           double episodesPerYear, Double durationMeanH, Double durationMedianH, Double durationP90H,
                           Double durationCv, Double mmHMean, Double mmHP90, Double max10Mean, Double max10P90) {}

    public record Transition(String from, String to, long count, Double probability) {}

    public record Accumulated(double xMm, double yMm, long events, double eventsPerYear, long reachY,
                              Double fractionReachY, Double hoursToYP25, Double hoursToYMedian, Double hoursToYP75) {}

    /** {@code hours}: horas com as 4 seguintes válidas; {@code hoursWithoutValidNext4h}: horas fora por falta de hora. */
    public record Next4h(String band, double fromMm, Double toMm, long hours, double hoursPerYear, Double p50Mm,
                         Double p90Mm, long hoursWithoutValidNext4h) {}

    public record DayRow(int year, long validHours, long daysWithStrongHour, long daysWithR60Moving,
                         long daysWith24hAtLeastY) {}

    public record MonthRow(int month, long validHours, long hoursMedium, long hoursStrong, Double fractionMediumOrStrong,
                           Double hoursMediumOrStrongPerYear) {}

    /** Colunas novas de cada evento. */
    public record EventExtra(Double max60minMovelMm, Double max10minMm, String classeInicio, Integer horasAtePico,
                             Double mmAntesDoPico) {}

    /** Evento em curso no fim da série (acumulado ao vivo). Sem evento: {@code inEvent = false}. */
    public record CurrentEvent(boolean inEvent, Instant startUtc, Instant lastWetHourEnd, Double accumulatedMm,
                               Integer hoursSinceStart, int missingHours, List<Instant> missingHourEnds) {}

    // ------------------------------------------------------------------------------------------------ classes

    public static String classOf(double mm, double[] cuts) {
        if (mm < cuts[0]) return "SECO";
        if (mm < cuts[1]) return "FRACA";
        if (mm < cuts[2]) return "MEDIA";
        return "FORTE";
    }

    public static void checkCuts(double[] cuts) {
        if (cuts == null || cuts.length != 3 || !(cuts[0] > 0 && cuts[0] < cuts[1] && cuts[1] < cuts[2]))
            throw new IllegalArgumentException("cortes das classes: 3 valores crescentes e positivos");
    }

    public static Cobertura coverage(List<Hour> hours) {
        long valid = 0;
        Map<String, Long> byStation = new TreeMap<>();
        for (Hour h : hours) {
            if (!h.valid()) continue;
            valid++;
            byStation.merge(h.stationId() == null ? "?" : h.stationId(), 1L, Long::sum);
        }
        Map<String, Double> pct = new LinkedHashMap<>();
        final long v = valid;
        byStation.entrySet().stream().sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .forEach(e -> pct.put(e.getKey(), round(100.0 * e.getValue() / v, 2)));
        return new Cobertura(hours.size(), valid, hours.isEmpty() ? 0 : round((double) valid / hours.size(), 4),
                round(valid / HOURS_PER_YEAR, 4), pct);
    }

    static double years(List<Hour> hours) {
        return hours.stream().filter(Hour::valid).count() / HOURS_PER_YEAR;
    }

    public static List<ClassRow> classes(List<Hour> hours, double[] cuts) {
        checkCuts(cuts);
        double years = years(hours);
        Map<String, List<Double>> mm = new HashMap<>(), max10 = new HashMap<>(), dur = new HashMap<>();
        for (String c : CLASSES) {
            mm.put(c, new ArrayList<>());
            max10.put(c, new ArrayList<>());
            dur.put(c, new ArrayList<>());
        }
        String cur = null;
        int run = 0;
        for (Hour h : hours) {
            String c = h.valid() ? classOf(h.mm(), cuts) : null;
            if (c != null) {
                mm.get(c).add(h.mm());
                if (h.max10Mm() != null) max10.get(c).add(h.max10Mm());
            }
            if (c != null && c.equals(cur)) {
                run++;
            } else {
                if (cur != null) dur.get(cur).add((double) run);
                cur = c;
                run = c == null ? 0 : 1;
            }
        }
        if (cur != null) dur.get(cur).add((double) run);
        Double[] bounds = {null, cuts[0], cuts[1], cuts[2], null};
        List<ClassRow> out = new ArrayList<>();
        for (int k = 0; k < CLASSES.size(); k++) {
            String c = CLASSES.get(k);
            List<Double> d = dur.get(c), v = mm.get(c), x = max10.get(c);
            Double mean = mean(d);
            out.add(new ClassRow(c, bounds[k], bounds[k + 1], v.size(), round(v.size() / years, 3), d.size(),
                    round(d.size() / years, 3), round(mean, 3), round(quantile(d, 0.5), 3), round(quantile(d, 0.9), 3),
                    mean == null || mean == 0 ? null : round(std(d) / mean, 3), round(mean(v), 3),
                    round(quantile(v, 0.9), 3), round(mean(x), 3), round(quantile(x, 0.9), 3)));
        }
        return out;
    }

    public static List<Transition> transitions(List<Hour> hours, double[] cuts) {
        long[][] n = new long[4][4];
        for (int i = 0; i + 1 < hours.size(); i++) {
            Hour a = hours.get(i), b = hours.get(i + 1);
            if (!a.valid() || !b.valid() || !b.end().equals(a.end().plus(Duration.ofHours(1)))) continue;
            n[CLASSES.indexOf(classOf(a.mm(), cuts))][CLASSES.indexOf(classOf(b.mm(), cuts))]++;
        }
        List<Transition> out = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            long row = Arrays.stream(n[i]).sum();
            for (int j = 0; j < 4; j++) {
                out.add(new Transition(CLASSES.get(i), CLASSES.get(j), n[i][j],
                        row == 0 ? null : round((double) n[i][j] / row, 4)));
            }
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ eventos

    /** Acumulado do evento até cada hora dele (inclusive), da primeira à última hora molhada; hora inválida soma 0. */
    static double[] cumulative(List<Hour> hours, DetectedEvent e) {
        double[] c = new double[e.lastIndex() - e.firstIndex() + 1];
        double s = 0;
        for (int k = e.firstIndex(); k <= e.lastIndex(); k++) {
            Double v = hours.get(k).mm();
            if (v != null) s += v;
            c[k - e.firstIndex()] = s;
        }
        return c;
    }

    public static EventExtra eventExtra(List<Hour> hours, List<Step> steps, DetectedEvent e, double[] cuts) {
        int peak = e.firstIndex();
        double max = -1, before = 0, run = 0;
        for (int k = e.firstIndex(); k <= e.lastIndex(); k++) {
            Double v = hours.get(k).mm();
            double x = v == null ? 0 : v;
            if (x > max) {
                max = x;
                peak = k;
                before = run;
            }
            run += x;
        }
        Double first = hours.get(e.firstIndex()).mm();
        double[] w = stepWindow(steps, e.startUtc(), e.endUtc());
        return new EventExtra(w == null ? null : round(w[0], 3), w == null ? null : round(w[1], 3),
                first == null ? null : classOf(first, cuts), peak - e.firstIndex(), round(before, 3));
    }

    /**
     * Maior soma móvel de 60 min (6 passos seguidos, todos com valor) e maior passo de 10 min, entre os passos com fim em
     * (from, to]. Nulo se não há passo com valor.
     */
    static double[] stepWindow(List<Step> steps, Instant from, Instant to) {
        double best60 = -1, best10 = -1;
        int n = steps.size();
        for (int i = 0; i < n; i++) {
            Step s = steps.get(i);
            if (!s.end().isAfter(from) || s.end().isAfter(to)) continue;
            if (s.mm() != null) best10 = Math.max(best10, s.mm());
            if (i < 5) continue;
            double sum = 0;
            boolean ok = true;
            for (int k = i - 5; k <= i; k++) {
                Double v = steps.get(k).mm();
                if (v == null || !steps.get(k).end().equals(s.end().minus(Duration.ofMinutes(10L * (i - k))))) {
                    ok = false;
                    break;
                }
                sum += v;
            }
            if (ok) best60 = Math.max(best60, sum);
        }
        if (best10 < 0) return null;
        return new double[]{best60 < 0 ? Double.NaN : best60, best10};
    }

    public static List<Accumulated> accumulated(List<Hour> hours, List<DetectedEvent> events, List<Double> xs, double y) {
        return accumulated(hours, events, xs, y, years(hours));
    }

    /** {@code years}: anos válidos da janela (a série pode ter margem antes e depois para fechar os eventos). */
    public static List<Accumulated> accumulated(List<Hour> hours, List<DetectedEvent> events, List<Double> xs, double y,
                                                double years) {
        List<Accumulated> out = new ArrayList<>();
        Map<DetectedEvent, double[]> cum = new HashMap<>();
        for (DetectedEvent e : events) cum.put(e, cumulative(hours, e));
        for (double x : xs) {
            long n = 0, reach = 0;
            List<Double> dh = new ArrayList<>();
            for (DetectedEvent e : events) {
                double[] c = cum.get(e);
                int ix = firstAtLeast(c, x);
                if (ix < 0) continue;
                n++;
                int iy = firstAtLeast(c, y);
                if (iy < 0) continue;
                reach++;
                dh.add((double) (iy - ix));
            }
            out.add(new Accumulated(x, y, n, round(n / years, 3), reach, n == 0 ? null : round((double) reach / n, 4),
                    round(quantile(dh, 0.25), 2), round(quantile(dh, 0.5), 2), round(quantile(dh, 0.75), 2)));
        }
        return out;
    }

    private static int firstAtLeast(double[] c, double lim) {
        for (int i = 0; i < c.length; i++) if (c[i] >= lim - 1e-9) return i;
        return -1;
    }

    /**
     * Chuva das 4 h seguintes (soma de t+1 a t+4, só quando as 4 são válidas: versão estrita, onda 21), nas horas
     * válidas de dentro de evento, por faixa do acumulado do evento até t. A hora com alguma das 4 seguintes sem valor
     * fica fora e é contada em {@code hoursWithoutValidNext4h}. {@code bands}: limites inferiores crescentes; a última
     * faixa é aberta.
     */
    public static List<Next4h> next4h(List<Hour> hours, List<DetectedEvent> events, List<Double> bands) {
        return next4h(hours, events, bands, years(hours));
    }

    public static List<Next4h> next4h(List<Hour> hours, List<DetectedEvent> events, List<Double> bands, double years) {
        List<List<Double>> vals = new ArrayList<>();
        long[] count = new long[bands.size()], missing = new long[bands.size()];
        for (int b = 0; b < bands.size(); b++) vals.add(new ArrayList<>());
        for (DetectedEvent e : events) {
            double[] c = cumulative(hours, e);
            for (int k = e.firstIndex(); k <= e.lastIndex(); k++) {
                if (!hours.get(k).valid()) continue;
                int b = band(bands, c[k - e.firstIndex()]);
                if (b < 0) continue;
                double s = 0;
                boolean all = k + 4 < hours.size();
                for (int j = k + 1; all && j <= k + 4; j++) {
                    Double v = hours.get(j).mm();
                    if (v == null) all = false;
                    else s += v;
                }
                if (!all) {
                    missing[b]++;
                    continue;
                }
                count[b]++;
                vals.get(b).add(s);
            }
        }
        List<Next4h> out = new ArrayList<>();
        for (int b = 0; b < bands.size(); b++) {
            Double to = b + 1 < bands.size() ? bands.get(b + 1) : null;
            String name = to == null ? ">=" + fmt(bands.get(b)) : fmt(bands.get(b)) + "-" + fmt(to);
            out.add(new Next4h(name, bands.get(b), to, count[b], round(count[b] / years, 3),
                    round(quantile(vals.get(b), 0.5), 3), round(quantile(vals.get(b), 0.9), 3), missing[b]));
        }
        return out;
    }

    private static int band(List<Double> bands, double v) {
        int b = -1;
        for (int i = 0; i < bands.size(); i++) if (v >= bands.get(i)) b = i;
        return b;
    }

    // ------------------------------------------------------------------------------------------------ dias e meses

    /** Sem a série de 10 min: a coluna da R60 móvel fica zerada. */
    public static List<DayRow> days(List<Hour> hours, double[] cuts, double y) {
        return days(hours, List.of(), cuts, y);
    }

    /**
     * Por ano local: dias com hora forte, dias com a R60 em janela móvel (6 passos de 10 min seguidos, todos com valor,
     * somando ≥ c3, dia local do fim da janela) e dias com alguma soma de 24 h (horas válidas) ≥ y terminando no dia.
     * {@code steps}: passos de 10 min cujas janelas contam (fim dentro da janela da tabela).
     */
    public static List<DayRow> days(List<Hour> hours, List<Step> steps, double[] cuts, double y) {
        Map<Integer, TreeSet<LocalDate>> r60 = new TreeMap<>();
        for (int i = 5; i < steps.size(); i++) {
            double sum = 0;
            boolean ok = true;
            for (int k = i - 5; k <= i && ok; k++) {
                Double v = steps.get(k).mm();
                ok = v != null && steps.get(k).end().equals(steps.get(i).end().minus(Duration.ofMinutes(10L * (i - k))));
                if (ok) sum += v;
            }
            if (ok && sum >= cuts[2] - 1e-9) {
                LocalDate d = steps.get(i).end().atZone(RECIFE).toLocalDate();
                r60.computeIfAbsent(d.getYear(), k -> new TreeSet<>()).add(d);
            }
        }
        Map<Integer, Long> valid = new TreeMap<>();
        Map<Integer, TreeSet<LocalDate>> strong = new TreeMap<>(), wet24 = new TreeMap<>();
        double[] v = new double[hours.size()];
        for (int i = 0; i < hours.size(); i++) v[i] = hours.get(i).mm() == null ? 0 : hours.get(i).mm();
        double run = 0;
        for (int i = 0; i < hours.size(); i++) {
            run += v[i];
            if (i >= 24) run -= v[i - 24];
            Hour h = hours.get(i);
            LocalDate d = h.end().atZone(RECIFE).toLocalDate();
            int yr = d.getYear();
            strong.computeIfAbsent(yr, k -> new TreeSet<>());
            wet24.computeIfAbsent(yr, k -> new TreeSet<>());
            if (!h.valid()) continue;
            valid.merge(yr, 1L, Long::sum);
            if (h.mm() >= cuts[2]) strong.get(yr).add(d);
            if (run >= y - 1e-9) wet24.get(yr).add(d);
        }
        List<DayRow> out = new ArrayList<>();
        for (int yr : strong.keySet()) {
            out.add(new DayRow(yr, valid.getOrDefault(yr, 0L), strong.get(yr).size(),
                    r60.getOrDefault(yr, new TreeSet<>()).size(), wet24.get(yr).size()));
        }
        return out;
    }

    public static List<MonthRow> seasonality(List<Hour> hours, double[] cuts) {
        long[] valid = new long[13], med = new long[13], strong = new long[13];
        for (Hour h : hours) {
            if (!h.valid()) continue;
            int m = h.end().atZone(RECIFE).getMonthValue();
            valid[m]++;
            String c = classOf(h.mm(), cuts);
            if ("MEDIA".equals(c)) med[m]++;
            if ("FORTE".equals(c)) strong[m]++;
        }
        int[] days = {0, 31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31};
        List<MonthRow> out = new ArrayList<>();
        for (int m = 1; m <= 12; m++) {
            Double f = valid[m] == 0 ? null : (double) (med[m] + strong[m]) / valid[m];
            double nominal = (m == 2 ? 28.25 : days[m]) * 24.0;
            out.add(new MonthRow(m, valid[m], med[m], strong[m], round(f, 5), f == null ? null : round(f * nominal, 2)));
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ ao vivo

    /**
     * Evento em curso no fim da série: usa o {@link RainEventDetector} com o mesmo intervalo seco. Há evento em curso se o
     * último evento detectado não fechou ({@code touchesSeriesEdge} pelo fim: menos de {@code dryGapHours} horas não
     * molhadas depois dele). Horas inválidas dentro do evento ou depois dele são listadas; nunca viram zero.
     */
    public static CurrentEvent currentEvent(List<Hour> hours, int dryGapHours) {
        if (hours.isEmpty()) return new CurrentEvent(false, null, null, null, null, 0, List.of());
        List<RainEventDetector.HourSample> s = hours.stream()
                .map(h -> new RainEventDetector.HourSample(h.end(), h.mm(), h.valid() ? 1 : 0, 1, List.of())).toList();
        List<DetectedEvent> ev = RainEventDetector.detect(s, new RainEventDetector.Rules(dryGapHours, 0.0, 1e9));
        if (ev.isEmpty()) return new CurrentEvent(false, null, null, null, null, missing(hours, 0).size(),
                missing(hours, 0));
        DetectedEvent last = ev.get(ev.size() - 1);
        int nonWetAfter = hours.size() - 1 - last.lastIndex();
        if (nonWetAfter >= dryGapHours) return new CurrentEvent(false, null, null, null, null, 0, List.of());
        List<Instant> miss = missing(hours, last.firstIndex());
        Instant end = hours.get(hours.size() - 1).end();
        return new CurrentEvent(true, last.startUtc(), last.endUtc(), round(last.totalMm(), 3),
                (int) Duration.between(last.startUtc(), end).toHours(), miss.size(), miss);
    }

    private static List<Instant> missing(List<Hour> hours, int from) {
        List<Instant> out = new ArrayList<>();
        for (int k = from; k < hours.size(); k++) if (!hours.get(k).valid()) out.add(hours.get(k).end());
        return out;
    }

    // ------------------------------------------------------------------------------------------------ apoio

    static Double quantile(List<Double> xs, double q) {
        if (xs == null || xs.isEmpty()) return null;
        double[] a = xs.stream().mapToDouble(Double::doubleValue).sorted().toArray();
        double pos = q * (a.length - 1);
        int lo = (int) Math.floor(pos);
        int hi = Math.min(lo + 1, a.length - 1);
        return a[lo] + (a[hi] - a[lo]) * (pos - lo);
    }

    static Double mean(List<Double> xs) {
        return xs == null || xs.isEmpty() ? null : xs.stream().mapToDouble(Double::doubleValue).average().orElse(0);
    }

    /** Desvio-padrão populacional (ddof = 0), como na fase 0. */
    static double std(List<Double> xs) {
        double m = mean(xs);
        return Math.sqrt(xs.stream().mapToDouble(x -> (x - m) * (x - m)).sum() / xs.size());
    }

    static Double round(Double v, int scale) {
        if (v == null || v.isNaN() || v.isInfinite()) return null;
        double f = Math.pow(10, scale);
        return Math.round(v * f) / f;
    }

    private static String fmt(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v);
    }
}
