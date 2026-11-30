package com.projeto.mapi.service.alagamento.impl;

import com.projeto.mapi.repository.analise.ShadowWeeklyReportRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Notas fixas do relatório semanal (decisões do Lucas de 30/11, bloco A do dado genérico). */
class ShadowWeeklyReportNotasTest {

    @SuppressWarnings("unchecked")
    static List<String> notas(Instant troca) {
        ShadowWeeklyReportRepository repo = mock(ShadowWeeklyReportRepository.class);
        when(repo.latestWeeks(1)).thenReturn(List.of(Map.of("slug", "AV_RECIFE_IBURA")));
        when(repo.firstCycleWithRainMethod("MAIS_PROXIMA")).thenReturn(troca);
        Map<String, Object> r = new ShadowWeeklyReportServiceImpl(repo, Clock.systemUTC(), true).latest(1).get(0);
        assertThat(r).containsEntry("slug", "AV_RECIFE_IBURA");
        return (List<String>) r.get("notas");
    }

    @Test
    void trazAsTresNotasEADataDaTroca() {
        List<String> n = notas(Instant.parse("2026-11-30T18:00:00Z"));
        assertThat(n).anySatisfy(s -> assertThat(s).contains("modos da Fase 13").contains("MAXIMO").contains("posição antiga"));
        assertThat(n).anySatisfy(s -> assertThat(s).contains("MAIS_PROXIMA").contains("2026-11-30T18:00:00Z"));
        assertThat(n).anySatisfy(s -> assertThat(s).contains("dia molhado").contains("escolha"));
    }

    @Test
    void semTrocaAindaDizQueEMaximo() {
        assertThat(notas(null)).anySatisfy(s -> assertThat(s).contains("ainda MAXIMO"));
    }
}
