package com.projeto.mapi.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Arquivo dos feeds "Dados Vivos" do CKAN do Recife (onda 18, V54). O portal promete só o dia atual, com atraso de até
 * 15 min; o que não é guardado no dia se perde. Recursos do conjunto "demandas-dos-cidadaos-e-servicos-dados-vivos-recife".
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "mapi.ckan-vivo")
public class CkanVivoProperties {
    private boolean enabled = true;
    private String baseUrl = "https://dados.recife.pe.gov.br";
    private long fixedRateMs = 900_000L;
    private long initialDelayMs = 120_000L;
    /** Solicitações 156 (EMLURB), SEDEC Solicitações e SEDEC Vistorias. */
    private List<String> resources = List.of(
            "f3b3a0ab-ac8f-4fe8-a1cc-c3afdd20081a",
            "2f8f3a95-c8dc-41dd-b396-e586276fed5c",
            "d7c98300-5043-4d6c-92d7-20a519b25366");
}
