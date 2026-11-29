package com.projeto.mapi.service.alagamento;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projeto.mapi.dto.AlagamentoPontoDTO;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Blocos canal e captação da resposta da IA (Fase 13). */
class FloodForecastMapperFase13Test {

    @Test
    void canalECaptacao() throws Exception {
        JsonNode f = new ObjectMapper().readTree("""
                {"canal": {"mode": "NIVEL", "status": "OK", "applied_to_level": true, "reason": null, "canal": "Canal X",
                           "comporta": "PRESUMIDA", "capacity_central_m3s": 2.55, "capacity_pessimist_m3s": 0.765,
                           "level_now_mdt_m": 0.95, "bank_mdt_m": 1.36, "street_mdt_m": 1.314, "overflow_now_cm": 0.0,
                           "overflow_cm": {"q50": {"1": 12.0, "3": 20.0, "6": 20.0}, "q95": {"1": 30.0}},
                           "text": "o Canal X transborda"},
                 "captacao": {"area_regra": "QUALQUER_VIA_CAPTACAO", "status": "OK", "applied_to_level": true,
                              "area_m2": 10879.0, "area_via_citada_m2": 1146.0, "upstream_inlets": 0, "text": "chega"}}""");
        AlagamentoPontoDTO.Factors x = FloodForecastMapper.factors(f);
        assertThat(x.canal().mode()).isEqualTo("NIVEL");
        assertThat(x.canal().appliedToLevel()).isTrue();
        assertThat(x.canal().comporta()).isEqualTo("PRESUMIDA");
        assertThat(x.canal().overflowCm().get("q50")).containsEntry("3", 20.0);
        assertThat(x.captacao().areaM2()).isEqualTo(10879.0);
        assertThat(x.captacao().areaViaCitadaM2()).isEqualTo(1146.0);
        assertThat(x.refluxo()).isNull();
    }
}
