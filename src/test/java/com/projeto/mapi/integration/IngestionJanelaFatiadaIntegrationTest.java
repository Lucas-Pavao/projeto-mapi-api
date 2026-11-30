package com.projeto.mapi.integration;

import com.projeto.mapi.service.ingestion.IngestionRunView;
import com.projeto.mapi.repository.ingestion.RawObservationRepository;
import com.projeto.mapi.support.AbstractIngestionTest;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import static com.projeto.mapi.support.TestSourceAdapter.r;
import static com.projeto.mapi.support.TestSourceAdapter.rec;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * Carga longa sem estourar a memória (run 8c7a0a29 da PED 2012–2021, 30/11/2026: OutOfMemoryError em countAbsent, que lia
 * o bruto inteiro da janela com o payload). O bruto é lido em fatias de {@code revalidate-slice-days}; a contagem de
 * ausentes lê só as chaves; um erro grave marca o run como FAILED em vez de deixá-lo em RUNNING.
 */
@TestPropertySource(properties = {"mapi.ingestion.revalidate-slice-days=2", "mapi.ingestion.revalidate-margin-days=1"})
class IngestionJanelaFatiadaIntegrationTest extends AbstractIngestionTest {

    private static final String S = "TEST_SRC";
    private static final long MAX_DIAS = 2 + 2 * 1 + 1;   // fatia + duas folgas + arredondamento para o dia

    @MockitoSpyBean RawObservationRepository raws;

    private static List<com.projeto.mapi.service.ingestion.RawRecord> dias(int n, double v) {
        List<com.projeto.mapi.service.ingestion.RawRecord> l = new ArrayList<>();
        for (int d = 1; d <= n; d++) {
            for (String h : List.of("00:00", "12:00", "23:00")) {
                l.add(rec("S1", String.format("2026-10-%02dT%s", d, h), r("precipitation", "PT1H", v)));
            }
        }
        return l;
    }

    private static long largura(String lo, String hi) {
        return ChronoUnit.DAYS.between(LocalDate.parse(lo), LocalDate.parse(hi));
    }

    @Test
    void ausentesContadosPorFatiaSoComAsChaves() {
        adapter.setBatches(dias(6, 1.0));
        refetch(S);
        List<com.projeto.mapi.service.ingestion.RawRecord> menos = new ArrayList<>(dias(6, 1.0));
        menos.remove(0);                                   // 01/10 00:00, na borda da primeira fatia
        menos.remove(menos.size() - 1);                    // 06/10 23:00
        adapter.setBatches(menos);
        clearInvocations(raws);
        IngestionRunView run = refetch(S);
        assertThat(run.absentInRefetch()).isEqualTo(2);
        verify(raws, never()).latestInTextWindow(anyString(), anyString(), anyString());
        ArgumentCaptor<String> lo = ArgumentCaptor.forClass(String.class), hi = ArgumentCaptor.forClass(String.class);
        verify(raws, atLeastOnce()).latestKeysInTextWindow(eq(S), lo.capture(), hi.capture());
        for (int i = 0; i < lo.getAllValues().size(); i++) {
            assertThat(largura(lo.getAllValues().get(i), hi.getAllValues().get(i))).isLessThanOrEqualTo(MAX_DIAS);
        }
    }

    @Test
    void revalidateLeCadaRegistroUmaVezPorFatia() {
        adapter.setBatches(dias(6, 1.0));
        refetch(S);
        clearInvocations(raws);
        IngestionRunView re = revalidate(S, Instant.parse("2026-10-01T00:00:00Z"), Instant.parse("2026-10-07T00:00:00Z"));
        assertThat(re.fetched()).isEqualTo(18);           // 6 dias x 3 horas, nenhum repetido na borda das fatias
        assertThat(re.obsInserted()).isZero();
        ArgumentCaptor<String> lo = ArgumentCaptor.forClass(String.class), hi = ArgumentCaptor.forClass(String.class);
        verify(raws, atLeastOnce()).latestInTextWindow(eq(S), lo.capture(), hi.capture());
        assertThat(lo.getAllValues()).hasSizeGreaterThan(1);
        for (int i = 0; i < lo.getAllValues().size(); i++) {
            assertThat(largura(lo.getAllValues().get(i), hi.getAllValues().get(i))).isLessThanOrEqualTo(MAX_DIAS);
        }
    }

    @Test
    void erroGraveMarcaORunComoFalhoEPropaga() {
        adapter.setBatches(dias(1, 1.0));
        adapter.setFailAfterBatches(new OutOfMemoryError("simulado"));
        assertThatThrownBy(() -> refetch(S)).isInstanceOf(OutOfMemoryError.class);
        assertThat(jdbc.queryForObject("SELECT status FROM ingestion_run ORDER BY started_at DESC LIMIT 1", String.class))
                .isIn("FAILED", "PARTIAL");
        assertThat(jdbc.queryForObject("SELECT error_summary FROM ingestion_run ORDER BY started_at DESC LIMIT 1", String.class))
                .contains("OutOfMemoryError");
    }
}
