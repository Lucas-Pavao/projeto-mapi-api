package com.projeto.mapi.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.projeto.mapi.service.ingestion.Hashing;
import com.projeto.mapi.support.AbstractApiIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MvcResult;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tabela de 5 anos (onda 21) contra TimescaleDB real (ADR 0004): série do ponto em point_rain_hourly_mp, sem blocos de
 * 10 min (as colunas de 10 min saem vazias, nunca zero).
 */
class RainTableIntegrationTest extends AbstractApiIntegrationTest {

    private static final String SLUG = "TESTE_TABELA_CHUVA";
    private static final Instant FROM = Instant.parse("2024-03-10T00:00:00Z");
    private static final Instant TO = Instant.parse("2024-03-20T00:00:00Z");

    @Autowired JdbcTemplate jdbc;
    long pid;

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM point_rain_hourly_mp WHERE flood_point_id IN (SELECT id FROM flood_points WHERE slug = ?)", SLUG);
        jdbc.update("""
                INSERT INTO flood_points (name, slug, latitude, longitude) SELECT 'teste tabela', ?, -9.51, -36.21
                WHERE NOT EXISTS (SELECT 1 FROM flood_points WHERE slug = ?)""", SLUG, SLUG);
        pid = jdbc.queryForObject("SELECT id FROM flood_points WHERE slug = ?", Long.class, SLUG);
        jdbc.update("INSERT INTO linkage_config (kind, radius_m, method, created_by) SELECT 'SENSOR_POINT', 5000, "
                + "'MAX_VALID_MONTHLY', 'test-tabela' WHERE NOT EXISTS (SELECT 1 FROM linkage_config WHERE created_by = 'test-tabela')");
        long cfg = jdbc.queryForObject("SELECT min(id) FROM linkage_config WHERE created_by = 'test-tabela'", Long.class);
        // série seca com folga; um evento de 2, 30 e 50 mm (acumulado 82) e uma hora sem leitura
        Map<Instant, Double> wet = Map.of(h("2024-03-12T10:00:00Z"), 2.0, h("2024-03-12T11:00:00Z"), 30.0,
                h("2024-03-12T12:00:00Z"), 50.0);
        Instant gap = h("2024-03-15T05:00:00Z");
        for (Instant t = FROM.minus(Duration.ofHours(90)); !t.isAfter(TO.plus(Duration.ofHours(10))); t = t.plus(Duration.ofHours(1))) {
            if (t.equals(gap)) continue;
            jdbc.update("INSERT INTO point_rain_hourly_mp (flood_point_id, hour_end_utc, value, source, station_id, "
                    + "station_distance_m, n_candidates, n_valid, n_valid_with_value, linkage_config_id, rule_version) "
                    + "VALUES (?, ?, ?, 'CEMADEN_PED', 'EST-A', 700.0, 1, 1, 1, ?, 'chuva-ponto-mp-v1')",
                    pid, Timestamp.from(t), wet.getOrDefault(t, 0.0), cfg);
        }
    }

    private static Instant h(String iso) {
        return Instant.parse(iso);
    }

    private MvcResult call(String secao, String format) throws Exception {
        return mockMvc.perform(as(get("/api/analise/eventos-chuva/tabela").param("slug", SLUG)
                        .param("from", FROM.toString()).param("to", TO.toString()).param("secao", secao)
                        .param("format", format).param("minEventMm", "0.2"), userToken()))
                .andReturn();
    }

    @Test
    void todasAsSecoesComNumerosFeitosAMao() throws Exception {
        MvcResult r = call("tudo", "json");
        assertThat(r.getResponse().getStatus()).isEqualTo(200);
        JsonNode b = objectMapper.readTree(r.getResponse().getContentAsString());
        JsonNode cob = b.get("cobertura").get(0);
        assertThat(cob.get("nominalHours").asLong()).isEqualTo(240);
        assertThat(cob.get("validHours").asLong()).isEqualTo(239);
        assertThat(cob.get("stationId").asText()).isEqualTo("EST-A");
        JsonNode forte = b.get("classes").get(3);
        assertThat(forte.get("classe").asText()).isEqualTo("FORTE");
        assertThat(forte.get("hours").asLong()).isEqualTo(2);
        assertThat(forte.get("episodes").asLong()).isEqualTo(1);
        assertThat(forte.get("max10Mean").isNull()).isTrue();          // sem série de 10 min: vazio, não zero
        JsonNode ev = b.get("eventos");
        assertThat(ev).hasSize(1);
        assertThat(ev.get(0).get("totalMm").asDouble()).isEqualTo(82.0);
        assertThat(ev.get(0).get("classeInicio").asText()).isEqualTo("FRACA");
        assertThat(ev.get(0).get("horasAtePico").asInt()).isEqualTo(2);
        assertThat(ev.get(0).get("mmAntesDoPico").asDouble()).isEqualTo(32.0);
        assertThat(ev.get(0).has("ckanOccurrenceSameDay")).isFalse();  // sem coluna de rótulo
        JsonNode x40 = b.get("acumulado").get(2);
        assertThat(x40.get("xMm").asDouble()).isEqualTo(40.0);
        assertThat(x40.get("events").asLong()).isEqualTo(1);
        assertThat(x40.get("hoursToYMedian").asDouble()).isEqualTo(0.0);   // passa 40 e 80 na mesma hora
        JsonNode dias = b.get("dias").get(0);
        assertThat(dias.get("daysWithStrongHour").asLong()).isEqualTo(1);
        assertThat(b.get("manifest").get("params").get("dryGapHours").asInt()).isEqualTo(6);
        assertThat(b.get("manifest").get("source").asText()).isEqualTo("CEMADEN_PED_MP");
        assertThat(b.get("manifest").get("sectionDatasetIds").size()).isEqualTo(8);
    }

    @Test
    void mesmoIntervaloDuasVezesDaOMesmoDatasetId() throws Exception {
        String a = call("tudo", "json").getResponse().getHeader("X-Dataset-Id");
        String c = call("tudo", "json").getResponse().getHeader("X-Dataset-Id");
        assertThat(a).isNotBlank().isEqualTo(c);
        MvcResult csv = call("classes", "csv");
        assertThat(csv.getResponse().getStatus()).isEqualTo(200);
        String body = csv.getResponse().getContentAsString();
        assertThat(body).startsWith("floodPointSlug,classe,");
        assertThat(csv.getResponse().getHeader("X-Dataset-Id")).isEqualTo(Hashing.sha256(body));
        assertThat(call("classes", "csv").getResponse().getHeader("X-Dataset-Id"))
                .isEqualTo(csv.getResponse().getHeader("X-Dataset-Id"));
    }

    @Test
    void csvSoComUmaSecaoEFonteSoDoPonto() throws Exception {
        assertThat(call("tudo", "csv").getResponse().getStatus()).isEqualTo(400);
        MvcResult r = mockMvc.perform(as(get("/api/analise/eventos-chuva/tabela").param("slug", SLUG)
                .param("from", FROM.toString()).param("to", TO.toString()).param("source", "ANA"), userToken())).andReturn();
        assertThat(r.getResponse().getStatus()).isEqualTo(400);
        MvcResult anon = mockMvc.perform(get("/api/analise/eventos-chuva/tabela").param("slug", SLUG)).andReturn();
        assertThat(anon.getResponse().getStatus()).isIn(401, 403);
    }
}
