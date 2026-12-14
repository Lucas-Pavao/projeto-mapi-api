package com.projeto.mapi.service.alerta.impl;

import com.projeto.mapi.config.AlertaProperties;
import com.projeto.mapi.dto.LiveAccumulationDTO;
import com.projeto.mapi.exception.InvalidRequestException;
import com.projeto.mapi.model.FloodPoint;
import com.projeto.mapi.repository.FloodPointRepository;
import com.projeto.mapi.repository.analise.PointRain10MinRepository;
import com.projeto.mapi.service.alerta.LiveAccumulationService;
import com.projeto.mapi.service.alerta.LiveQualityControl;
import com.projeto.mapi.service.alerta.PointRain10MinComposer;
import com.projeto.mapi.service.analise.RainTableCalculator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Acumulado do evento ao vivo (onda 21, fase 3), em modo sombra. Para cada ponto ativo: a série de 10 min do alerta
 * (mesmos blocos, checagem do mês, controle de qualidade ao vivo e método da chuva do ponto do ciclo do alerta, ADRs 0026,
 * 0028 e 0037), somada em horas cheias, e o evento em curso por {@link RainTableCalculator#currentEvent}, a mesma classe
 * da tabela de 5 anos. Hora cheia só tem valor com os 6 passos cobertos; passo sem estação válida a até 5 km deixa a hora
 * sem valor e liga {@code acumuladoIncompleto}. Não grava nada e não é lido pelo alerta.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class LiveAccumulationServiceImpl implements LiveAccumulationService {

    static final int LOOKBACK_EXTRA_H = 72;
    private static final double LOAD_KM = 11.0;   // 5 km da regra + 6 km da vizinhança do pico isolado, como o alerta

    private final FloodPointRepository points;
    private final PointRain10MinRepository rainRepo;
    private final LiveQualityControl liveQc;
    private final AlertaProperties props;
    private final Clock clock;

    @Override
    public LiveAccumulationDTO current(int dryGapHours) {
        if (dryGapHours < 1 || dryGapHours > 24) throw new InvalidRequestException("dryGapHours entre 1 e 24");
        Instant now = clock.instant();
        int lookback = LOOKBACK_EXTRA_H + dryGapHours;
        Instant to = now.truncatedTo(ChronoUnit.MINUTES);
        Instant from = to.truncatedTo(ChronoUnit.HOURS).minus(Duration.ofHours(lookback));
        var metodo = props.getRain().getMetodoChuvaPonto();
        List<LiveAccumulationDTO.Point> out = new ArrayList<>();
        for (FloodPoint p : points.findAll().stream().filter(fp -> Boolean.TRUE.equals(fp.getActive()))
                .sorted(Comparator.comparing(FloodPoint::getSlug)).toList()) {
            var blocks = rainRepo.blocks(p.getId(), from, to, LOAD_KM);
            var month = rainRepo.monthStatus(blocks.stream().map(PointRain10MinRepository.Block::canonicalId).distinct()
                    .toList(), from, to);
            var series = PointRain10MinComposer.compose(blocks, month, from, to, liveQc.filterFor(p.getId(), blocks, now),
                    metodo);
            out.add(point(p.getSlug(), series.slots(), series.newestReading(), dryGapHours));
        }
        return new LiveAccumulationDTO(now, metodo.name(), dryGapHours, lookback, "SOMBRA", out, List.of(
                "Série: PointRain10MinComposer com os blocos, a checagem do mês, o controle ao vivo e o método do alerta.",
                "Hora cheia (t-1h, t] com valor só se os 6 passos de 10 min têm valor; senão fica sem valor (nunca zero).",
                "Evento: RainEventDetector com dryGapHours (hora molhada > 0), via RainTableCalculator.currentEvent.",
                "Só horas cheias até a da leitura mais nova; a hora corrente sai à parte em mmHoraCorrente.",
                "acumuladoIncompleto: há hora sem valor no evento ou depois dele (nenhuma estação válida a até 5 km cobriu "
                        + "algum passo). O acumulado é um piso.",
                "Modo sombra: nada é gravado e o alerta não lê este número."));
    }

    /** Puro: passos de 10 min → horas cheias → evento em curso. Visível para teste. */
    static LiveAccumulationDTO.Point point(String slug, List<PointRain10MinComposer.Slot> slots, Instant newest,
                                           int dryGapHours) {
        Instant lastFull = newest == null ? null : AlertaCycleServiceImpl.PointRain10MinComposerAccess.ceil(newest).truncatedTo(ChronoUnit.HOURS);
        List<RainTableCalculator.Hour> hours = new ArrayList<>();
        Double current = null;
        if (lastFull != null) {
            java.util.Map<Instant, double[]> byHour = new java.util.TreeMap<>();   // fim da hora -> {soma, passos com valor}
            for (var s : slots) {
                Instant h = s.end().truncatedTo(ChronoUnit.HOURS).equals(s.end()) ? s.end()
                        : s.end().truncatedTo(ChronoUnit.HOURS).plus(Duration.ofHours(1));
                double[] a = byHour.computeIfAbsent(h, k -> new double[2]);
                if (s.mm() != null) {
                    a[0] += s.mm();
                    a[1]++;
                }
            }
            for (var e : byHour.entrySet()) {
                if (e.getKey().isAfter(lastFull)) {
                    if (e.getValue()[1] > 0) current = round(e.getValue()[0]);
                    continue;
                }
                double[] a = e.getValue();
                hours.add(new RainTableCalculator.Hour(e.getKey(), a[1] == 6 ? round(a[0]) : null, null, null));
            }
        }
        var c = RainTableCalculator.currentEvent(hours, dryGapHours);
        return new LiveAccumulationDTO.Point(slug, c.inEvent(), c.startUtc(), c.lastWetHourEnd(), c.accumulatedMm(),
                c.hoursSinceStart(), c.missingHours(), c.missingHourEnds(), c.inEvent() && c.missingHours() > 0, current,
                lastFull, newest);
    }

    private static double round(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }
}
