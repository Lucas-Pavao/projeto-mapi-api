package com.projeto.mapi.service.analise;

import com.projeto.mapi.service.analise.RainEventDetector.DetectedEvent;
import com.projeto.mapi.service.analise.RainTableCalculator.Hour;
import com.projeto.mapi.service.analise.RainTableCalculator.Step;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

/** Tabela de 5 anos (onda 21): casos pequenos feitos à mão para cada seção. */
class RainTableCalculatorTest {

    private static final Instant T0 = Instant.parse("2024-03-12T01:00:00Z");   // fim da 1ª hora
    private static final double[] CUTS = {0.2, 5.03, 25.15};

    private static List<Hour> hours(Double... mm) {
        List<Hour> out = new ArrayList<>();
        for (int i = 0; i < mm.length; i++) out.add(new Hour(T0.plus(Duration.ofHours(i)), mm[i], null, mm[i] == null ? null : "A"));
        return out;
    }

    private static List<DetectedEvent> events(List<Hour> h, int gap, double min) {
        var s = h.stream().map(x -> new RainEventDetector.HourSample(x.end(), x.mm(), x.mm() == null ? 0 : 1, 1, List.of())).toList();
        return RainEventDetector.detect(s, new RainEventDetector.Rules(gap, min, 60.1));
    }

    @Test
    void classeDaHoraPelosCortes() {
        assertThat(RainTableCalculator.classOf(0.1, CUTS)).isEqualTo("SECO");
        assertThat(RainTableCalculator.classOf(0.2, CUTS)).isEqualTo("FRACA");
        assertThat(RainTableCalculator.classOf(5.03, CUTS)).isEqualTo("MEDIA");
        assertThat(RainTableCalculator.classOf(25.15, CUTS)).isEqualTo("FORTE");
        assertThatThrownBy(() -> RainTableCalculator.checkCuts(new double[]{1, 0.5, 3})).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void episodiosFechamEmHoraInvalidaETransicaoSoEntreValidas() {
        // seco seco | inválida | seco fraca fraca média seco
        List<Hour> h = hours(0.0, 0.0, null, 0.0, 1.0, 2.0, 6.0, 0.0);
        var cls = RainTableCalculator.classes(h, CUTS);
        var seco = cls.get(0);
        assertThat(seco.hours()).isEqualTo(4);
        assertThat(seco.episodes()).isEqualTo(3);                         // [0,1], [3], [7]
        assertThat(seco.durationMeanH()).isCloseTo(4.0 / 3, within(1e-3));
        var fraca = cls.get(1);
        assertThat(fraca.episodes()).isEqualTo(1);
        assertThat(fraca.durationMeanH()).isEqualTo(2.0);
        assertThat(fraca.mmHMean()).isEqualTo(1.5);
        assertThat(fraca.durationCv()).isEqualTo(0.0);
        var tr = RainTableCalculator.transitions(h, CUTS);
        long total = tr.stream().mapToLong(RainTableCalculator.Transition::count).sum();
        assertThat(total).isEqualTo(5);                                   // 7 pares, 2 tocam a inválida
        var secoSeco = tr.stream().filter(t -> t.from().equals("SECO") && t.to().equals("SECO")).findFirst().orElseThrow();
        assertThat(secoSeco.count()).isEqualTo(1);
        assertThat(secoSeco.probability()).isEqualTo(0.5);
    }

    @Test
    void coberturaContaHorasValidasEEstacoes() {
        var c = RainTableCalculator.coverage(hours(0.0, null, 1.0, 2.0));
        assertThat(c.nominalHours()).isEqualTo(4);
        assertThat(c.validHours()).isEqualTo(3);
        assertThat(c.validFraction()).isEqualTo(0.75);
        assertThat(c.stationPct()).containsEntry("A", 100.0);
    }

    @Test
    void acumuladoHorasEntrePassarXEPassarY() {
        // acumulado 20, 40, 50, 60, 90: passa 40 na hora 1 e 80 na hora 4
        List<Hour> h = hours(0.0, 20.0, 20.0, 10.0, 10.0, 30.0, 0.0, 0.0, 0.0, 0.0);
        var ev = events(h, 3, 0.2);
        var a = RainTableCalculator.accumulated(h, ev, List.of(40.0, 100.0), 80.0, 1.0);
        assertThat(a.get(0).events()).isEqualTo(1);
        assertThat(a.get(0).reachY()).isEqualTo(1);
        assertThat(a.get(0).hoursToYMedian()).isEqualTo(3.0);
        assertThat(a.get(1).events()).isZero();
        assertThat(a.get(1).fractionReachY()).isNull();
    }

    @Test
    void proximas4hEstritaExigeAsQuatroHorasValidas() {
        // evento 2, null, 4, 8 (o detector junta: 1 hora não molhada < 3); depois seco
        List<Hour> h = hours(0.0, 2.0, null, 4.0, 8.0, 0.0, 0.0, 0.0, 0.0);
        var ev = events(h, 3, 0.2);
        assertThat(ev).hasSize(1);
        var n = RainTableCalculator.next4h(h, ev, List.of(0.0, 10.0), 1.0);
        // horas válidas do evento: índice 1 (acum 2), 3 (acum 6), 4 (acum 14). O índice 1 tem a hora 2 sem valor nas 4
        // seguintes: sai (versão estrita) e conta em hoursWithoutValidNext4h. Índice 3: 8+0+0+0 = 8; índice 4: 0.
        assertThat(n.get(0).hours()).isEqualTo(1);
        assertThat(n.get(0).hoursWithoutValidNext4h()).isEqualTo(1);
        assertThat(n.get(0).p50Mm()).isEqualTo(8.0);
        assertThat(n.get(1).hours()).isEqualTo(1);
        assertThat(n.get(1).band()).isEqualTo(">=10");
        assertThat(n.get(1).p50Mm()).isEqualTo(0.0);
    }

    @Test
    void colunasNovasDoEvento() {
        List<Hour> h = hours(0.0, 1.0, 3.0, 30.0, 2.0, 0.0, 0.0, 0.0, 0.0);
        var ev = events(h, 3, 0.2).get(0);
        List<Step> steps = new ArrayList<>();
        for (int k = 0; k < 6 * 9; k++) {
            Instant end = T0.minus(Duration.ofHours(1)).plus(Duration.ofMinutes(10L * (k + 1)));
            double v = k >= 18 && k < 24 ? 5.0 : 0.1;                       // a hora de índice 3 tem 6 × 5 mm
            steps.add(new Step(end, k == 40 ? null : v));
        }
        var x = RainTableCalculator.eventExtra(h, steps, ev, CUTS);
        assertThat(x.classeInicio()).isEqualTo("FRACA");
        assertThat(x.horasAtePico()).isEqualTo(2);
        assertThat(x.mmAntesDoPico()).isEqualTo(4.0);
        assertThat(x.max10minMm()).isEqualTo(5.0);
        assertThat(x.max60minMovelMm()).isEqualTo(30.0);
    }

    @Test
    void diasComHoraForteESoma24h() {
        Double[] v = new Double[48];
        java.util.Arrays.fill(v, 0.0);
        v[5] = 30.0;   // forte; dia local de 2024-03-12 (fim 06:00Z = 03:00 local)
        v[6] = 60.0;   // soma de 24 h chega a 90
        var d = RainTableCalculator.days(hours(v), CUTS, 80.0);
        assertThat(d).singleElement().satisfies(r -> {
            assertThat(r.year()).isEqualTo(2024);
            assertThat(r.daysWithStrongHour()).isEqualTo(1);
            assertThat(r.daysWith24hAtLeastY()).isEqualTo(2);              // 12/03 e 13/03 (a soma de 24 h segue >= 80)
        });
    }

    @Test
    void r60MovelPorDiaLocalExigeSeisPassosComValor() {
        // 7 passos de 5 mm a partir de 12/03 02:10Z (23:10 local do dia 11): a janela de 6 passos passa de 25,15 em 03:00Z
        // (00:00 local do dia 12) e em 03:10Z; um passo sem valor depois corta a janela seguinte
        Instant t = Instant.parse("2024-03-12T02:00:00Z");
        List<Step> steps = new ArrayList<>();
        for (int k = 1; k <= 12; k++) steps.add(new Step(t.plus(Duration.ofMinutes(10L * k)), k <= 7 ? Double.valueOf(5.0) : k == 8 ? null : Double.valueOf(0.0)));
        var d = RainTableCalculator.days(hours(0.0, 0.0), steps, CUTS, 80.0);
        assertThat(d).singleElement().satisfies(r -> assertThat(r.daysWithR60Moving()).isEqualTo(1));   // só o dia 12
        // 6 × 4 mm = 24 mm não liga
        List<Step> fracos = steps.stream().map(s -> new Step(s.end(), s.mm() == null ? (Double) null : Double.valueOf(Math.min(s.mm(), 4.0)))).toList();
        assertThat(RainTableCalculator.days(hours(0.0, 0.0), fracos, CUTS, 80.0).get(0).daysWithR60Moving()).isZero();
    }

    @Test
    void sazonalidadePorMesLocal() {
        var s = RainTableCalculator.seasonality(hours(0.0, 6.0, 30.0, 1.0), CUTS);
        var mar = s.get(2);
        assertThat(mar.month()).isEqualTo(3);
        assertThat(mar.hoursMedium()).isEqualTo(1);
        assertThat(mar.hoursStrong()).isEqualTo(1);
        assertThat(mar.fractionMediumOrStrong()).isEqualTo(0.5);
    }

    @Test
    void eventoEmCursoNoFimDaSerieENuncaZeraHoraFaltando() {
        var c = RainTableCalculator.currentEvent(hours(0.0, 0.0, 5.0, null, 7.0, 0.0), 3);
        assertThat(c.inEvent()).isTrue();
        assertThat(c.startUtc()).isEqualTo(T0.plus(Duration.ofHours(1)));
        assertThat(c.accumulatedMm()).isEqualTo(12.0);
        assertThat(c.missingHours()).isEqualTo(1);
        assertThat(c.hoursSinceStart()).isEqualTo(4);
        var fechado = RainTableCalculator.currentEvent(hours(5.0, 0.0, 0.0, 0.0), 3);
        assertThat(fechado.inEvent()).isFalse();
    }

    @Test
    void quantilLinearComoOPandas() {
        assertThat(RainTableCalculator.quantile(List.of(1.0, 2.0, 3.0, 4.0), 0.9)).isCloseTo(3.7, within(1e-9));
        assertThat(RainTableCalculator.quantile(List.of(), 0.5)).isNull();
    }
}
