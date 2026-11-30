package com.projeto.mapi.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.FileSystemResource;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Modos da Fase 13 por ponto no application.yml de produção (ADR 0035; segunda rodada, emenda 4 do pré-registro): o que
 * passou no critério e as duas decisões do Lucas (Ibura A, Mascarenhas B). O application.yml de teste não tem este bloco.
 */
class FisicaPontosYamlTest {

    private static Map<String, AlertaProperties.Fisica.Ponto> pontos() throws Exception {
        List<PropertySource<?>> s = new YamlPropertySourceLoader().load("main", new FileSystemResource("src/main/resources/application.yml"));
        StandardEnvironment env = new StandardEnvironment();
        s.forEach(env.getPropertySources()::addLast);
        return Binder.get(env).bind("mapi.alerta.fisica", AlertaProperties.Fisica.class).get().getPontos();
    }

    @Test
    void iburaComAreaPorQualquerViaECanalSoInformando() throws Exception {
        AlertaProperties.Fisica.Ponto p = pontos().get("AV_RECIFE_IBURA");
        assertThat(p.getAreaRegra()).isEqualTo("QUALQUER_VIA_CAPTACAO");   // decisão do Lucas (29/11)
        assertThat(p.getCanalModo()).isEqualTo("INFO");                      // D: 23,4 dias/ano com a bomba > 12,73
        assertThat(p.getRefluxoRegra()).isEqualTo("CARGA");
        assertThat(p.getLimpezaModo()).isEqualTo("NIVEL");
    }

    @Test
    void mascarenhasComCarga() throws Exception {
        AlertaProperties.Fisica.Ponto p = pontos().get("MASCARENHAS_IMBIRIBEIRA");
        assertThat(p).isNotNull();
        assertThat(p.getRefluxoRegra()).isEqualTo("CARGA");                  // decisão do Lucas (29/11)
        assertThat(p.getAreaRegra()).isEqualTo("VIA_CITADA");
        assertThat(p.getLimpezaModo()).isNull();                             // C não passou: fica o geral
    }

    @Test
    void derbyComAsQuatroRegras() throws Exception {
        AlertaProperties.Fisica.Ponto p = pontos().get("AGAMENON_DERBY");
        assertThat(List.of(p.getAreaRegra(), p.getRefluxoRegra(), p.getCanalModo(), p.getLimpezaModo()))
                .containsExactly("QUALQUER_VIA_CAPTACAO", "CARGA", "NIVEL", "NIVEL");
    }
}
