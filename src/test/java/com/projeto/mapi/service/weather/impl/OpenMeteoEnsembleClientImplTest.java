package com.projeto.mapi.service.weather.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.projeto.mapi.config.ExternalRestClientFactory;
import com.projeto.mapi.config.HttpTimeoutProperties;
import com.projeto.mapi.service.weather.OpenMeteoEnsembleClient.Batch;
import com.projeto.mapi.service.weather.OpenMeteoEnsembleClient.HourStats;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

/** Resumo dos membros do ensemble: só UTC, membro ausente fica fora da conta, hora sem membro não vira linha. */
class OpenMeteoEnsembleClientImplTest {

    private final OpenMeteoEnsembleClientImpl client = new OpenMeteoEnsembleClientImpl(
            "https://ensemble-api.open-meteo.com/v1", new ExternalRestClientFactory(new HttpTimeoutProperties()),
            new ObjectMapper());

    @Test
    void resumeOsMembrosPorHora() {
        String body = """
                {"latitude":-8.1,"longitude":-34.9,"utc_offset_seconds":0,
                 "hourly":{"time":["2026-12-12T10:00","2026-12-12T11:00","2026-12-12T12:00"],
                           "precipitation":[0.0,6.0,null],
                           "precipitation_member01":[2.0,12.0,null],
                           "precipitation_member02":[0.0,null,null],
                           "precipitation_member03":[1.0,0.5,null],
                           "temperature_2m":[25,25,25]}}""";
        Batch b = client.parse(body);
        assertThat(b.hours()).hasSize(2);                                // 12h sem membro: fora
        HourStats h10 = b.hours().get(0);
        assertThat(h10.hourEndUtc()).isEqualTo(Instant.parse("2026-12-12T10:00:00Z"));
        assertThat(h10.nMembers()).isEqualTo(4);
        assertThat(h10.meanMm()).isCloseTo(0.75, within(1e-9));
        assertThat(h10.maxMm()).isEqualTo(2.0);
        assertThat(h10.fracGe1()).isCloseTo(0.5, within(1e-9));
        assertThat(h10.fracGe5()).isZero();
        HourStats h11 = b.hours().get(1);                                 // membro02 ausente: 3 membros
        assertThat(h11.nMembers()).isEqualTo(3);
        assertThat(h11.p50Mm()).isEqualTo(6.0);
        assertThat(h11.fracGe5()).isCloseTo(2.0 / 3, within(1e-9));
        assertThat(h11.fracGe10()).isCloseTo(1.0 / 3, within(1e-9));
        assertThat(b.rawHash()).hasSize(64);
    }

    @Test
    void quantilLinearComoNumpy() {
        double[] s = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10};
        assertThat(OpenMeteoEnsembleClientImpl.quantile(s, 0.1)).isCloseTo(1.0, within(1e-9));
        assertThat(OpenMeteoEnsembleClientImpl.quantile(s, 0.9)).isCloseTo(9.0, within(1e-9));
        assertThat(OpenMeteoEnsembleClientImpl.quantile(new double[]{0, 10}, 0.5)).isCloseTo(5.0, within(1e-9));
    }

    @Test
    void recusaForaDeUtcErroDaOrigemESemMembros() {
        assertThatThrownBy(() -> client.parse("{\"utc_offset_seconds\":-10800,\"hourly\":{\"time\":[],\"precipitation\":[]}}"))
                .hasMessageContaining("UTC");
        assertThatThrownBy(() -> client.parse("{\"error\":true,\"reason\":\"Invalid model\"}"))
                .hasMessageContaining("Invalid model");
        assertThatThrownBy(() -> client.parse("{\"utc_offset_seconds\":0,\"hourly\":{\"time\":[\"2026-12-12T10:00\"],\"rain\":[1]}}"))
                .hasMessageContaining("membros");
    }

    /** Respostas reais para Ibura (-8,12; -34,94), coletadas em 2026-12-12 15:16 UTC com timezone=UTC e forecast_days=3. */
    @ParameterizedTest
    @CsvSource({"ecmwf_ifs025_ensemble, 51", "ecmwf_aifs025_ensemble, 51", "ncep_gefs025, 31"})
    void respostaRealDeIbura_pegaTodosOsMembros(String model, int members) throws IOException {
        String body;
        try (InputStream in = getClass().getResourceAsStream("/open-meteo-ensemble/ibura-" + model + "-20261212.json")) {
            body = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        Batch b = client.parse(body);
        assertThat(b.hours()).hasSize(72);
        assertThat(b.hours()).allSatisfy(h -> assertThat(h.nMembers()).isEqualTo(members));
        assertThat(b.hours().get(0).hourEndUtc()).isEqualTo(Instant.parse("2026-12-12T00:00:00Z"));
        assertThat(b.gridLat()).isEqualTo(-8.0);
        assertThat(b.gridLon()).isEqualTo(-35.0);
    }
}
