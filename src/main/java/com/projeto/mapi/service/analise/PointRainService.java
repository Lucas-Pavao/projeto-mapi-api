package com.projeto.mapi.service.analise;

import com.projeto.mapi.dto.PointRainRebuildDTO;

import java.time.Instant;

/** Checagem espacial mensal e série horária de chuva por ponto, com o vínculo da chuva medida (ADR 0022). */
public interface PointRainService {

    String SOURCE = "CEMADEN_PED";
    String RULE_VERSION = "chuva-ponto-v4";
    /** Regra da série pela estação mais próxima (ADR 0037), na tabela point_rain_hourly_mp. */
    String RULE_VERSION_MP = "chuva-ponto-mp-v1";
    String LINKAGE_METHOD = "MAX_VALID_MONTHLY";

    /** Recalcula as três tabelas derivadas para horas com fim em (from, to]; from e to em hora cheia UTC. */
    default PointRainRebuildDTO rebuild(Instant from, Instant to) {
        return rebuild(from, to, com.projeto.mapi.service.alerta.PointRain10MinComposer.Metodo.MAXIMO);
    }

    /**
     * Com o método (ADR 0037): MAXIMO refaz as três tabelas da regra chuva-ponto-v4; MAIS_PROXIMA só escreve a série horária
     * em point_rain_hourly_mp (a checagem e o vínculo são os mesmos e não são regravados). Apaga e regrava a faixa pedida da
     * tabela do método (exceção à regra de não sobrescrever: é derivado e recalculável, docs/INGESTAO.md).
     */
    PointRainRebuildDTO rebuild(Instant from, Instant to, com.projeto.mapi.service.alerta.PointRain10MinComposer.Metodo metodo);
}
