package com.projeto.mapi.service.weather.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.projeto.mapi.config.ExternalRestClientFactory;
import com.projeto.mapi.config.HttpTimeoutProperties;
import com.projeto.mapi.service.weather.OpenMeteoModelClient.Batch;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Leitura da resposta do Open-Meteo: só UTC, ausente fica ausente, erro da origem falha alto. */
class OpenMeteoModelClientImplTest {

    private final OpenMeteoModelClientImpl client = new OpenMeteoModelClientImpl("https://api.open-meteo.com/v1",
            "https://previous-runs-api.open-meteo.com/v1", "https://single-runs-api.open-meteo.com/v1",
            new ExternalRestClientFactory(new HttpTimeoutProperties()), new ObjectMapper());

    /** Resposta real da Single Runs API (rodada de 01/06/2025 06 UTC, 5 pontos ativos, consultada em 2026-12-12). */
    @Test
    void rodadaAvulsaReal_umLotePorPontoNaOrdem() throws Exception {
        String body = new String(getClass().getResourceAsStream("/open-meteo-single-runs/ifs-5pontos-2025060106.json")
                .readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        var r = client.parseSingleRun(200, body, 5);
        assertThat(r.available()).isTrue();
        assertThat(r.perPoint()).hasSize(5);
        assertThat(r.rawHash()).hasSize(64);
        var ibura = r.perPoint().get(0);
        assertThat(ibura.gridLat()).isEqualTo(-8.119508);
        assertThat(ibura.gridLon()).isEqualTo(-34.952972);
        assertThat(ibura.hours()).hasSize(24);
        assertThat(ibura.hours().get(0).hourEndUtc()).isEqualTo(Instant.parse("2025-06-01T06:00:00Z"));
        assertThat(ibura.hours().get(0).precipMm()).isNull();          // hora 0 da rodada: sem chuva, nunca zero
        assertThat(ibura.hours().get(1).precipMm()).isEqualTo(0.2);
        assertThat(ibura.hours().get(0).cape()).isEqualTo(150.0);
        assertThat(r.perPoint().get(1).gridLat()).isEqualTo(-8.049209);   // CIN e Derby caem na mesma célula
        assertThat(r.perPoint().get(2).gridLat()).isEqualTo(-8.049209);
    }

    @Test
    void rodadaForaDoArquivo_viraIndisponivel_outraRecusaEhFalha() {
        String fora = "{\"reason\":\"The requested model run is not available. Model: ecmwf_ifs, run: 2024-03-13T18:00Z\",\"error\":true}";
        var r = client.parseSingleRun(400, fora, 5);
        assertThat(r.available()).isFalse();
        assertThat(r.reason()).contains("not available");
        assertThat(r.perPoint()).isEmpty();
        assertThatThrownBy(() -> client.parseSingleRun(400, "{\"error\":true,\"reason\":\"Parameter run invalid\"}", 5))
                .hasMessageContaining("recusou");
        assertThatThrownBy(() -> client.parseSingleRun(429, "{}", 5)).hasMessageContaining("429");
        String um = "{\"latitude\":-8.1,\"longitude\":-34.9,\"utc_offset_seconds\":0,"
                + "\"hourly\":{\"time\":[\"2025-06-01T06:00\"],\"precipitation\":[null],\"cape\":[10]}}";
        assertThat(client.parseSingleRun(200, um, 1).perPoint()).hasSize(1);
        assertThatThrownBy(() -> client.parseSingleRun(200, um, 5)).hasMessageContaining("1 pontos para 5");
    }

    @Test
    void parametroRunSemSegundosEmUtc() {
        assertThat(OpenMeteoModelClientImpl.RUN_FORMAT.format(Instant.parse("2024-03-14T06:00:00Z"))).isEqualTo("2024-03-14T06:00");
    }

    @Test
    void horaTerminaNoCarimbo_ausenteFicaAusente() {
        String body = """
                {"latitude":-8.0,"longitude":-35.0,"utc_offset_seconds":0,
                 "hourly":{"time":["2026-11-22T10:00","2026-11-22T11:00"],"precipitation_previous_day1":[1.2,null],
                           "cape_previous_day1":[300,null]}}""";
        Batch b = client.parse(body, "precipitation_previous_day1", "cape_previous_day1");
        assertThat(b.hours()).hasSize(2);
        assertThat(b.hours().get(0).hourEndUtc()).isEqualTo(Instant.parse("2026-11-22T10:00:00Z"));
        assertThat(b.hours().get(1).precipMm()).isNull();
        assertThat(b.rawHash()).hasSize(64);
    }

    @Test
    void recusaRespostaForaDeUtcEErroDaOrigem() {
        assertThatThrownBy(() -> client.parse("{\"utc_offset_seconds\":-10800,\"hourly\":{\"time\":[],\"precipitation\":[]}}",
                "precipitation", null)).hasMessageContaining("UTC");
        assertThatThrownBy(() -> client.parse("{\"error\":true,\"reason\":\"Invalid value\"}", "precipitation", null))
                .hasMessageContaining("Invalid value");
    }
}
