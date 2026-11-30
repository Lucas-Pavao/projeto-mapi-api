package com.projeto.mapi.service.alerta.impl;

import com.projeto.mapi.config.AlertaProperties;
import com.projeto.mapi.config.LimpezaProperties;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Modos por ponto da Fase 13: tudo desligado por padrão; a maré vai à IA com o refluxo ou com o canal ligados. */
class FisicaPontoTest {

    @Test
    void padraoTudoDesligado() {
        AlertaProperties.Fisica f = new AlertaProperties().getFisica();
        AlertaProperties.Fisica.Ponto p = AlertaCycleServiceImpl.fisicaDoPonto(f, "AV_RECIFE_IBURA");
        assertThat(p.getAreaRegra()).isEqualTo("VIA_CITADA");
        assertThat(p.getRefluxoRegra()).isEqualTo("LINEAR");
        assertThat(p.getCanalModo()).isEqualTo("OFF");
    }

    @Test
    void mareComRefluxoOuCanal() {
        AlertaProperties.Refluxo.Saida s = new AlertaProperties.Refluxo().getPontos().get("AV_RECIFE_IBURA");
        assertThat(AlertaCycleServiceImpl.precisaMare("OFF", s, "OFF")).isFalse();
        assertThat(AlertaCycleServiceImpl.precisaMare("INFO", s, "OFF")).isTrue();
        assertThat(AlertaCycleServiceImpl.precisaMare("OFF", s, "INFO")).isTrue();
        assertThat(AlertaCycleServiceImpl.precisaMare("OFF", null, "NIVEL")).isTrue();
        assertThat(AlertaCycleServiceImpl.precisaMare("NIVEL", null, "OFF")).isFalse();
    }

    @Test
    void limpezaPorPontoSobrepoeAGeral() {
        AlertaProperties.Fisica.Ponto p = new AlertaProperties.Fisica.Ponto();
        assertThat(AlertaCycleServiceImpl.limpezaModo(true, "INFO", p)).isEqualTo("INFO");
        p.setLimpezaModo("NIVEL");
        assertThat(AlertaCycleServiceImpl.limpezaModo(true, "INFO", p)).isEqualTo("NIVEL");
        assertThat(AlertaCycleServiceImpl.limpezaModo(false, "INFO", p)).isEqualTo("OFF");
    }

    @Test
    void galeriaEntupidaComFonte() {
        assertThat(new LimpezaProperties().getFEntupida()).isEqualTo(0.6);
    }
}
