package com.projeto.mapi.service.alerta.impl;

import com.projeto.mapi.service.alerta.PointRain10MinComposer.Slot;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Acumulado ao vivo (onda 21, fase 3): passos de 10 min → horas cheias → evento em curso. Casos feitos à mão. */
class LiveAccumulationServiceImplTest {

    private static final Instant T0 = Instant.parse("2026-12-14T00:00:00Z");

    /** Passos de 10 min a partir de T0; valor por hora (mm por passo), null = passo sem estação. */
    private static List<Slot> slots(Double[][] porHora) {
        List<Slot> out = new ArrayList<>();
        int k = 0;
        for (Double[] h : porHora) {
            for (Double v : h) {
                k++;
                out.add(new Slot(T0.plus(Duration.ofMinutes(10L * k)), v, v == null ? null : "A", v == null ? 0 : 1, false, 10, null, 0.7));
            }
        }
        return out;
    }

    private static Double[] hora(Double v) {
        return new Double[]{v, v, v, v, v, v};
    }

    @Test
    void eventoEmCursoSomaHorasCheiasEHoraCorrenteFicaAParte() {
        Double[][] h = {hora(0.0), hora(1.0), hora(2.0), {0.5, 0.5, null, null, null, null}};
        List<Slot> s = slots(h);
        Instant newest = T0.plus(Duration.ofMinutes(10L * 20));   // 03:20: a 4ª hora tem só 2 passos
        var p = LiveAccumulationServiceImpl.point("P", s, newest, 6);
        assertThat(p.emEvento()).isTrue();
        assertThat(p.inicioUtc()).isEqualTo(T0.plus(Duration.ofHours(1)));
        assertThat(p.mmSomados()).isEqualTo(18.0);                 // 6 + 12
        assertThat(p.horasDesdeInicio()).isEqualTo(2);
        assertThat(p.mmHoraCorrente()).isEqualTo(1.0);
        assertThat(p.ultimaHoraCheiaUtc()).isEqualTo(T0.plus(Duration.ofHours(3)));
        assertThat(p.acumuladoIncompleto()).isFalse();
    }

    @Test
    void passoSemEstacaoDeixaHoraSemValorELigaIncompleto() {
        Double[][] h = {hora(1.0), {1.0, 1.0, null, 1.0, 1.0, 1.0}, hora(1.0)};
        var p = LiveAccumulationServiceImpl.point("P", slots(h), T0.plus(Duration.ofHours(3)), 6);
        assertThat(p.emEvento()).isTrue();
        assertThat(p.mmSomados()).isEqualTo(12.0);                 // a hora do meio não vira 5 nem 0: fica de fora
        assertThat(p.horasFaltando()).isEqualTo(1);
        assertThat(p.horasFaltandoUtc()).containsExactly(T0.plus(Duration.ofHours(2)));
        assertThat(p.acumuladoIncompleto()).isTrue();
    }

    @Test
    void semLeituraNaoHaEvento() {
        var p = LiveAccumulationServiceImpl.point("P", List.of(), null, 6);
        assertThat(p.emEvento()).isFalse();
        assertThat(p.mmSomados()).isNull();
    }
}
