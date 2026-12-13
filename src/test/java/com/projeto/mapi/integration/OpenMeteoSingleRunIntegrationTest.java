package com.projeto.mapi.integration;

import com.projeto.mapi.service.ingestion.Hashing;
import com.projeto.mapi.service.weather.OpenMeteoModelClient;
import com.projeto.mapi.service.weather.OpenMeteoModelClient.Batch;
import com.projeto.mapi.service.weather.OpenMeteoModelClient.Hour;
import com.projeto.mapi.service.weather.OpenMeteoModelClient.SingleRun;
import com.projeto.mapi.service.weather.OpenMeteoModelService;
import com.projeto.mapi.service.weather.impl.OpenMeteoModelServiceImpl;
import com.projeto.mapi.support.AbstractApiIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.AopTestUtils;

import java.lang.reflect.Method;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Rodadas avulsas do ECMWF IFS 9 km (V57, ADR 0048): janela depois da publicação, controle retomável, rodada fora do arquivo. */
class OpenMeteoSingleRunIntegrationTest extends AbstractApiIntegrationTest {

    static final Instant OLD_MISSING = Instant.parse("2024-03-14T06:00:00Z");

    @Autowired OpenMeteoModelService service;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean OpenMeteoModelClient client;

    private final Set<Instant> unavailable = new HashSet<>();
    private final Set<Instant> failing = new HashSet<>();

    @BeforeEach
    void clean() {
        // a ordem dos testes no CI não garante ponto ativo deixado por outra classe
        jdbc.update("INSERT INTO flood_points (name, slug, latitude, longitude, active) "
                + "SELECT 'Ponto SR', 'SR_PONTO', -8.12, -34.95, true WHERE NOT EXISTS (SELECT 1 FROM flood_points WHERE slug = 'SR_PONTO')");
        jdbc.update("UPDATE flood_points SET active = true WHERE slug = 'SR_PONTO'");
        jdbc.update("DELETE FROM open_meteo_model_hour WHERE product = 'single_run'");
        jdbc.update("DELETE FROM open_meteo_single_run");
        unavailable.clear();
        failing.clear();
        // tudo já carregado até 3 dias atrás, menos uma rodada antiga
        jdbc.update("""
                INSERT INTO open_meteo_single_run (model, run_init_utc, status, issued_before_utc, points, rows_inserted, checked_at)
                SELECT 'ecmwf_ifs', g, 'OK', g + interval '8 hours', 5, 80, now()
                FROM generate_series(timestamptz '2024-03-14 00:00+00', now() - interval '3 days', interval '6 hours') g
                WHERE g <> timestamptz '2024-03-14 06:00+00'
                """);
        when(client.singleRun(any(double[].class), any(double[].class), eq("ecmwf_ifs"), any(Instant.class), anyInt()))
                .thenAnswer(inv -> {
                    double[] lats = inv.getArgument(0);
                    Instant init = inv.getArgument(3);
                    int hours = inv.getArgument(4);
                    if (failing.contains(init)) throw new IllegalStateException("Single Runs API respondeu HTTP 429");
                    String body = "{\"run\":\"" + init + "\",\"marca\":\"" + UUID.randomUUID() + "\"}";
                    if (unavailable.contains(init)) {
                        return new SingleRun(false, "The requested model run is not available.", body, Hashing.sha256(body), List.of());
                    }
                    List<Batch> per = new ArrayList<>();
                    for (int p = 0; p < lats.length; p++) {
                        List<Hour> hs = new ArrayList<>();
                        for (int i = 0; i < hours; i++) hs.add(new Hour(init.plus(Duration.ofHours(i)), i == 0 ? null : 0.5, 100.0));
                        per.add(new Batch(body, Hashing.sha256(body), -8.12, -34.95, hs));
                    }
                    return new SingleRun(true, null, body, Hashing.sha256(body), per);
                });
    }

    private int pass() throws Exception {
        Object impl = AopTestUtils.getTargetObject(service);
        Method m = OpenMeteoModelServiceImpl.class.getDeclaredMethod("collectSingleRuns");
        m.setAccessible(true);
        return (int) m.invoke(impl);
    }

    private int points() {
        return jdbc.queryForObject("SELECT count(*) FROM flood_points WHERE active", Integer.class);
    }

    @Test
    void gravaAs16HorasDepoisDaPublicacao_eRegistraARodada() throws Exception {
        unavailable.add(OLD_MISSING);
        int n = pass();
        assertThat(n).isPositive();
        // rodada recente qualquer, já gravada: 16 horas por ponto, de início + 9 h a início + 24 h, publicada em início + 8 h
        OffsetDateTime init = jdbc.queryForObject("""
                SELECT max(run_init_utc) FROM open_meteo_single_run WHERE status = 'OK' AND rows_inserted > 0""", OffsetDateTime.class);
        Instant i0 = init.toInstant();
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM open_meteo_model_hour WHERE product = 'single_run' AND model = 'ecmwf_ifs' AND run_init_utc = ?""",
                Integer.class, init)).isEqualTo(points() * 16);
        assertThat(jdbc.queryForObject("""
                SELECT min(hour_end_utc) FROM open_meteo_model_hour WHERE product = 'single_run' AND run_init_utc = ?""",
                OffsetDateTime.class, init).toInstant()).isEqualTo(i0.plus(Duration.ofHours(9)));
        assertThat(jdbc.queryForObject("""
                SELECT max(hour_end_utc) FROM open_meteo_model_hour WHERE product = 'single_run' AND run_init_utc = ?""",
                OffsetDateTime.class, init).toInstant()).isEqualTo(i0.plus(Duration.ofHours(24)));
        assertThat(jdbc.queryForObject("""
                SELECT DISTINCT issued_before_utc FROM open_meteo_model_hour WHERE product = 'single_run' AND run_init_utc = ?""",
                OffsetDateTime.class, init).toInstant()).isEqualTo(i0.plus(Duration.ofHours(8)));
        assertThat(jdbc.queryForObject("SELECT rows_inserted FROM open_meteo_single_run WHERE run_init_utc = ?", Integer.class, init))
                .isEqualTo(points() * 16);
        // pede 25 horas (0 a 24): a publicação (8 h) mais a janela (16 h)
        verify(client, org.mockito.Mockito.atLeastOnce()).singleRun(any(double[].class), any(double[].class), eq("ecmwf_ifs"),
                any(Instant.class), eq(25));
        // a rodada antiga fora do arquivo fica registrada, sem linha
        assertThat(jdbc.queryForObject("SELECT status FROM open_meteo_single_run WHERE run_init_utc = ?", String.class,
                OffsetDateTime.parse("2024-03-14T06:00:00Z"))).isEqualTo("INDISPONIVEL");
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM raw_observation WHERE source = 'OPEN_METEO_FORECAST' AND station_id LIKE 'single_run|ecmwf_ifs|%'""",
                Integer.class)).isPositive();
        assertThat(jdbc.queryForObject("""
                SELECT status FROM ingestion_run WHERE source = 'OPEN_METEO_FORECAST' AND kind = 'BACKFILL'
                ORDER BY started_at DESC LIMIT 1""", String.class)).isEqualTo("OK");
        // nada sai da janela: nenhuma hora de antes da publicação
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM open_meteo_model_hour WHERE product = 'single_run' AND hour_end_utc <= issued_before_utc""",
                Integer.class)).isZero();

        // segunda volta: nada a pedir para a antiga (conferida bem depois de 48 h do início)
        int again = pass();
        assertThat(again).isZero();
        verify(client, org.mockito.Mockito.times(1)).singleRun(any(double[].class), any(double[].class), eq("ecmwf_ifs"),
                eq(OLD_MISSING), anyInt());
    }

    @Test
    void pontosNaMesmaCelula_umaCoordenadaPorCelula_gravaParaTodos() throws Exception {
        // dois pontos ativos, no mínimo; o cliente simulado devolve a mesma célula para todos
        jdbc.update("INSERT INTO flood_points (name, slug, latitude, longitude, active) "
                + "SELECT 'Ponto SR 2', 'SR_PONTO2', -8.13, -34.96, true WHERE NOT EXISTS (SELECT 1 FROM flood_points WHERE slug = 'SR_PONTO2')");
        jdbc.update("UPDATE flood_points SET active = true WHERE slug = 'SR_PONTO2'");
        try {
            int pts = points();
            // primeira volta: célula ainda desconhecida, uma coordenada por ponto
            pass();
            verify(client).singleRun(argThat(a -> a.length == pts), any(double[].class), eq("ecmwf_ifs"), eq(OLD_MISSING), anyInt());
            // a mesma rodada pedida de novo: agora uma coordenada só, e as horas gravadas para todos os pontos
            OffsetDateTime old = OffsetDateTime.parse("2024-03-14T06:00:00Z");
            jdbc.update("DELETE FROM open_meteo_model_hour WHERE product = 'single_run' AND run_init_utc = ?", old);
            jdbc.update("DELETE FROM open_meteo_single_run WHERE run_init_utc = ?", old);
            pass();
            verify(client).singleRun(argThat(a -> a.length == 1), any(double[].class), eq("ecmwf_ifs"), eq(OLD_MISSING), anyInt());
            assertThat(jdbc.queryForObject("""
                    SELECT count(*) FROM open_meteo_model_hour WHERE product = 'single_run' AND run_init_utc = ?""",
                    Integer.class, old)).isEqualTo(pts * 16);
            assertThat(jdbc.queryForObject("SELECT rows_inserted FROM open_meteo_single_run WHERE run_init_utc = ?",
                    Integer.class, old)).isEqualTo(pts * 16);
        } finally {
            jdbc.update("UPDATE flood_points SET active = false WHERE slug = 'SR_PONTO2'");
        }
    }

    @Test
    void rodadaRecenteIndisponivelEhPedidaDeNovo_falhaEncerraAVolta() throws Exception {
        long step = 6 * 3600;
        Instant last = Instant.ofEpochSecond(Math.floorDiv(Instant.now().minus(Duration.ofHours(8)).getEpochSecond(), step) * step);
        unavailable.add(last);
        failing.add(OLD_MISSING);                            // a antiga falha (429): a volta para nela
        pass();
        assertThat(jdbc.queryForObject("SELECT status FROM open_meteo_single_run WHERE run_init_utc = ?", String.class,
                OffsetDateTime.ofInstant(last, java.time.ZoneOffset.UTC))).isEqualTo("INDISPONIVEL");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM open_meteo_single_run WHERE run_init_utc = ?", Integer.class,
                OffsetDateTime.parse("2024-03-14T06:00:00Z"))).isZero();
        assertThat(jdbc.queryForObject("""
                SELECT status FROM ingestion_run WHERE source = 'OPEN_METEO_FORECAST' AND kind = 'BACKFILL'
                ORDER BY started_at DESC LIMIT 1""", String.class)).isEqualTo("PARTIAL");

        unavailable.clear();
        failing.clear();
        pass();                                              // a recente chegou ao arquivo; a antiga é retomada
        assertThat(jdbc.queryForObject("SELECT status FROM open_meteo_single_run WHERE run_init_utc = ?", String.class,
                OffsetDateTime.ofInstant(last, java.time.ZoneOffset.UTC))).isEqualTo("OK");
        assertThat(jdbc.queryForObject("SELECT status FROM open_meteo_single_run WHERE run_init_utc = ?", String.class,
                OffsetDateTime.parse("2024-03-14T06:00:00Z"))).isEqualTo("OK");
    }

    @Test
    void ordem_recentesPrimeiroDaMaisNova_depoisAsAntigas() throws Exception {
        Object impl = AopTestUtils.getTargetObject(service);
        Method m = OpenMeteoModelServiceImpl.class.getDeclaredMethod("pendingSingleRuns", Instant.class);
        m.setAccessible(true);
        Instant now = Instant.now();
        @SuppressWarnings("unchecked")
        List<Instant> todo = (List<Instant>) m.invoke(impl, now);
        assertThat(todo).isNotEmpty();
        int recentes = (int) todo.stream().filter(t -> t.isAfter(now.minus(Duration.ofHours(48)))).count();
        assertThat(recentes).isPositive();
        assertThat(todo.subList(0, recentes)).isSortedAccordingTo(java.util.Comparator.reverseOrder());
        assertThat(todo.get(recentes)).isEqualTo(OLD_MISSING);           // depois das recentes, a mais antiga que falta
        assertThat(todo.subList(recentes, todo.size())).isSorted();
        assertThat(todo.get(0).plus(Duration.ofHours(8))).isBeforeOrEqualTo(now);   // só rodada já publicada
        verify(client, never()).singleRun(any(double[].class), any(double[].class), any(), any(), anyInt());
    }
}
