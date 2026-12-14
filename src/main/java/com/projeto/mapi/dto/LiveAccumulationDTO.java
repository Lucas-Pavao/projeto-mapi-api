package com.projeto.mapi.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

/**
 * Acumulado do evento de chuva ao vivo, por ponto, em MODO SOMBRA (onda 21, fase 3): não muda o alerta. Mesma lógica da
 * tabela de 5 anos ({@code RainTableCalculator.currentEvent}) sobre a série de 10 min do alerta, somada em horas cheias.
 */
@Schema(description = "Acumulado do evento ao vivo por ponto (sombra; não muda o alerta)")
public record LiveAccumulationDTO(Instant asOf, String metodo, int dryGapHours, int lookbackHours, String mode,
                                  List<Point> points, List<String> rules) {

    public record Point(
            String floodPointSlug,
            @Schema(description = "Há evento em curso: o último evento detectado não fechou (menos de dryGapHours horas "
                    + "não molhadas depois dele)") boolean emEvento,
            @Schema(description = "Início do evento (início da primeira hora molhada), UTC") Instant inicioUtc,
            @Schema(description = "Fim da última hora molhada, UTC") Instant ultimaHoraMolhadaUtc,
            @Schema(description = "Chuva somada no evento, horas cheias com valor (mm)") Double mmSomados,
            @Schema(description = "Horas do início do evento até a última hora cheia") Integer horasDesdeInicio,
            @Schema(description = "Horas cheias sem valor dentro do evento ou depois dele (nunca viram zero)") int horasFaltando,
            List<Instant> horasFaltandoUtc,
            @Schema(description = "Verdadeiro quando falta hora e nenhuma estação válida a até 5 km cobriu o passo: o "
                    + "acumulado é um piso, não o total") boolean acumuladoIncompleto,
            @Schema(description = "Chuva dos passos de 10 min da hora corrente, ainda incompleta (mm)") Double mmHoraCorrente,
            @Schema(description = "Última hora cheia considerada (fim, UTC)") Instant ultimaHoraCheiaUtc,
            @Schema(description = "Leitura mais nova da série") Instant leituraMaisNova) {}
}
