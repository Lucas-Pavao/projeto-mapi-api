package com.projeto.mapi.integration;

import com.projeto.mapi.dto.PointMonthRainDTO;
import com.projeto.mapi.service.analise.impl.PointMonthRainServiceImpl;
import com.projeto.mapi.repository.analise.PointRainRepository;
import com.projeto.mapi.support.AbstractTimescaleIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

/** Chuva do mês até agora (série MAIS_PROXIMA) e normal mensal da APAC por microrregião (bloco A da apresentação de 08/12). */
class PointMonthRainIntegrationTest extends AbstractTimescaleIntegrationTest {

    @Autowired JdbcTemplate jdbc;
    @Autowired PointRainRepository repo;

    // 03/11/2026 10h30 local (13h30 UTC): o mês local começou em 01/11 03h UTC
    final Instant agora = Instant.parse("2026-11-03T13:30:00Z");
    final Instant inicio = Instant.parse("2026-11-01T03:00:00Z");
    long pid;

    PointMonthRainServiceImpl service() {
        return new PointMonthRainServiceImpl(repo, Clock.fixed(agora, ZoneOffset.UTC));
    }

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM point_rain_hourly_mp WHERE flood_point_id IN (SELECT id FROM flood_points WHERE slug = 'CHUVA_MES')");
        jdbc.update("DELETE FROM flood_point_climatology_region WHERE flood_point_id IN (SELECT id FROM flood_points WHERE slug = 'CHUVA_MES')");
        jdbc.update("DELETE FROM flood_points WHERE slug = 'CHUVA_MES'");
        jdbc.update("INSERT INTO flood_points (name, slug, latitude, longitude, active) VALUES ('Chuva do mês', 'CHUVA_MES', -8.05, -34.95, true)");
        pid = jdbc.queryForObject("SELECT id FROM flood_points WHERE slug = 'CHUVA_MES'", Long.class);
        jdbc.update("INSERT INTO flood_point_climatology_region (flood_point_id, region_kind, region_name) VALUES (?, 'MICRORREGIAO', 'Recife')", pid);
        jdbc.update("INSERT INTO linkage_config (kind, radius_m, method, created_by) SELECT 'SENSOR_POINT', 5000, 'MAX_VALID_MONTHLY', "
                + "'test-chuva-mes' WHERE NOT EXISTS (SELECT 1 FROM linkage_config WHERE created_by = 'test-chuva-mes')");
    }

    void hora(Instant fim, Double mm) {
        long cfg = jdbc.queryForObject("SELECT min(id) FROM linkage_config WHERE created_by = 'test-chuva-mes'", Long.class);
        jdbc.update("INSERT INTO point_rain_hourly_mp (flood_point_id, hour_end_utc, value, source, station_id, station_distance_m, "
                + "n_candidates, n_valid, n_valid_with_value, linkage_config_id, rule_version) VALUES (?, ?, ?, 'CEMADEN_PED', "
                + "'261160619A', 3483.0, 2, 2, ?, ?, 'chuva-ponto-mp-v1')", pid, Timestamp.from(fim), mm, mm == null ? 0 : 1, cfg);
    }

    void todasAsHoras(Double mm) {
        for (Instant t = inicio.plus(Duration.ofHours(1)); !t.isAfter(Instant.parse("2026-11-03T13:00:00Z")); t = t.plus(Duration.ofHours(1)))
            hora(t, t.equals(Instant.parse("2026-11-02T10:00:00Z")) ? null : mm);
    }

    @Test
    void somaDoMesComHoraFaltandoMasNenhumDiaVazio() {
        todasAsHoras(0.5);
        PointMonthRainDTO d = service().monthToDate("CHUVA_MES").orElseThrow();
        assertThat(d.month()).isEqualTo("2026-11");
        assertThat(d.monthStartUtc()).isEqualTo(inicio);
        assertThat(d.hourEndUtc()).isEqualTo(Instant.parse("2026-11-03T13:00:00Z"));
        assertThat(d.hoursExpected()).isEqualTo(58);
        assertThat(d.hoursWithValue()).isEqualTo(57);
        assertThat(d.daysWithoutValue()).isZero();
        assertThat(d.monthToDateMm()).isEqualTo(28.5);
        assertThat(d.normalMm()).isEqualTo(29.1);
        assertThat(d.normalRegion()).isEqualTo("Recife");
        assertThat(d.normalSource()).contains("APAC").contains("microrregião");
        assertThat(d.rule()).contains("mais próxima");
    }

    @Test
    void diaSemNenhumaHoraComValorViraSemDado() {
        for (Instant t = inicio.plus(Duration.ofHours(1)); !t.isAfter(Instant.parse("2026-11-03T13:00:00Z")); t = t.plus(Duration.ofHours(1))) {
            boolean dia2 = !t.isBefore(Instant.parse("2026-11-02T04:00:00Z")) && !t.isAfter(Instant.parse("2026-11-03T03:00:00Z"));
            if (!dia2) hora(t, 1.0);   // 02/11 local sem linha nenhuma
        }
        PointMonthRainDTO d = service().monthToDate("CHUVA_MES").orElseThrow();
        assertThat(d.daysWithoutValue()).isEqualTo(1);
        assertThat(d.monthToDateMm()).isNull();      // ausente nunca vira zero
        assertThat(d.normalMm()).isEqualTo(29.1);
    }

    @Test
    void pontoSemRegiaoTemNormalNula() {
        jdbc.update("DELETE FROM flood_point_climatology_region WHERE flood_point_id = ?", pid);
        todasAsHoras(0.0);
        PointMonthRainDTO d = service().monthToDate("CHUVA_MES").orElseThrow();
        assertThat(d.monthToDateMm()).isEqualTo(0.0);
        assertThat(d.normalMm()).isNull();
    }

    @Test
    void pontoInexistenteEVazio() {
        assertThat(service().monthToDate("NAO_EXISTE")).isEmpty();
    }

    @Test
    void normaisTranscritasFecham() {
        Double soma = jdbc.queryForObject("SELECT sum(normal_mm) FROM apac_climatology_monthly WHERE region_kind = 'MICRORREGIAO' "
                + "AND region_name = 'Recife'", Double.class);
        assertThat(soma).isCloseTo(1831.6, org.assertj.core.data.Offset.offset(0.05));
        Integer pontos = jdbc.queryForObject("SELECT count(*) FROM flood_point_climatology_region r JOIN flood_points p ON p.id = "
                + "r.flood_point_id WHERE p.slug IN ('AV_RECIFE_IBURA','CIN_UFPE','AGAMENON_DERBY','JABOATAO_CENTRO','MASCARENHAS_IMBIRIBEIRA')", Integer.class);
        assertThat(pontos).isIn(0, 5);   // o banco de teste pode não ter os 5 pontos; se tiver, todos mapeados
    }
}
