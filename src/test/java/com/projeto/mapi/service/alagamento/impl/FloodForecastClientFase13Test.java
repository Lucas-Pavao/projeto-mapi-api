package com.projeto.mapi.service.alagamento.impl;

import com.projeto.mapi.service.alagamento.FloodForecastClient;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Pedido à IA com os modos da Fase 13 (docs/PRE-REGISTRO-FISICA-CANAIS.md). Com os padrões, o corpo é o de antes. */
class FloodForecastClientFase13Test {

    private static final List<Double> MARE = Collections.nCopies(42, 1.2);

    private static Map<String, Object> corpo(FloodForecastClient.Factors f) {
        return FloodForecastClientImpl.body(-8.1, -34.9, List.of(), null, List.of(0.0), null, "OK", 5.0, 10.0, f);
    }

    @Test
    void padraoNaoMandaCamposNovos() {
        Map<String, Object> b = corpo(new FloodForecastClient.Factors("OFF", null, null, null, null, 0.0, null, "OFF", null,
                null, null, null, 0.0, 0.5));
        assertThat(b).doesNotContainKeys("canal_mode", "area_regra", "refluxo_regra", "street_mdt_m", "tide_nr_m");
    }

    @Test
    void canalLigadoMandaMareMesmoComRefluxoDesligado() {
        Map<String, Object> b = corpo(new FloodForecastClient.Factors("OFF", MARE, -0.72, 0.6, 0.821, 0.0, -0.369, "OFF",
                null, null, null, null, 0.6, 0.5, "VIA_CITADA", "CARGA", "NIVEL", 1.31));
        assertThat(b).containsEntry("canal_mode", "NIVEL").containsEntry("refluxo_regra", "CARGA")
                .containsEntry("street_mdt_m", 1.31).containsEntry("outlet_sill_mdt_m", -0.72).containsEntry("delta_m", 0.821)
                .containsKey("tide_nr_m").doesNotContainKey("refluxo_mode").doesNotContainKey("area_regra");
    }

    @Test
    void areaPorQualquerVia() {
        Map<String, Object> b = corpo(new FloodForecastClient.Factors("OFF", null, null, null, null, 0.0, null, "OFF", null,
                null, null, null, 0.6, 0.5, "QUALQUER_VIA_CAPTACAO", "LINEAR", "OFF", null));
        assertThat(b).containsEntry("area_regra", "QUALQUER_VIA_CAPTACAO").doesNotContainKey("tide_nr_m");
    }
}
