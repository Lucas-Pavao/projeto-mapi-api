package com.projeto.mapi.service.alagamento;

import com.projeto.mapi.dto.AlagamentoPontoDTO;
import com.projeto.mapi.model.FloodPoint;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Alerta de alagamento por regressão por ponto (V38), avaliado dentro do ciclo do alerta por ponto (ADR 0026). */
public interface FloodForecastService {

    /** Entrada que o ciclo já tem: série medida, terreno e a estação da leitura mais nova. */
    record Input(List<Double> rain10min, FloodForecastClient.Terrain terrain, String terrainStatus, Double rainLastHourMm,
                 String rainStation, Double rainStationKm, double trYears, double teMinutes,
                 FloodForecastClient.Factors factors) {
        public Input(List<Double> rain10min, FloodForecastClient.Terrain terrain, String terrainStatus, Double rainLastHourMm,
                     String rainStation, Double rainStationKm, double trYears, double teMinutes) {
            this(rain10min, terrain, terrainStatus, rainLastHourMm, rainStation, rainStationKm, trYears, teMinutes,
                    FloodForecastClient.Factors.NONE);
        }
    }

    /** Avalia, grava e devolve o estado do ponto. Nunca lança por falha da IA: vira SEM_DADO com motivo. */
    AlagamentoPontoDTO evaluate(UUID cycleId, Instant now, FloodPoint p, Input in);

    /**
     * Avalia o ponto no instante {@code asOf} de um dia passado, SEM gravar (reprodução de evento real, ADR 0034): mesma IA,
     * mesmas entradas, o resultado não entra em flood_forecast_point, na validação nem no relatório semanal.
     */
    default AlagamentoPontoDTO simulate(FloodPoint p, Input in, Instant asOf) {
        throw new UnsupportedOperationException("reprodução não implementada");
    }

    /** Último estado de cada ponto ativo. */
    List<AlagamentoPontoDTO> current();

    /** Histórico por ponto nas últimas {@code hours} horas (relatório e linha do tempo). */
    com.projeto.mapi.dto.AlagamentoHistoricoDTO history(int hours);

    /** Versões da IA e o último ciclo (tela Dados). */
    com.projeto.mapi.dto.AlagamentoStatusDTO status();

    boolean enabled();

    boolean shadow();
}
