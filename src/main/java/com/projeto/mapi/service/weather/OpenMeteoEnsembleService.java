package com.projeto.mapi.service.weather;

import java.util.List;
import java.util.Map;

/** Gravação ao vivo dos ensembles do Open-Meteo (V56). Nada aqui entra no rain_v1, no alerta ou na tela. */
public interface OpenMeteoEnsembleService {

    /** Para cada ponto ativo e modelo, grava o resumo dos membros das próximas 48 h se a resposta mudou. */
    int collectLive();

    /** Linhas por modelo (admin). */
    List<Map<String, Object>> summary();
}
