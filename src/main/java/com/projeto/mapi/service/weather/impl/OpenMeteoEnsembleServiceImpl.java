package com.projeto.mapi.service.weather.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.projeto.mapi.config.IngestionProperties;
import com.projeto.mapi.model.FloodPoint;
import com.projeto.mapi.repository.FloodPointRepository;
import com.projeto.mapi.repository.analise.OpenMeteoEnsembleRepository;
import com.projeto.mapi.repository.ingestion.IngestionRunRepository;
import com.projeto.mapi.service.ingestion.IngestionKind;
import com.projeto.mapi.service.ingestion.IngestionMode;
import com.projeto.mapi.service.ingestion.RunCounters;
import com.projeto.mapi.service.weather.OpenMeteoEnsembleClient;
import com.projeto.mapi.service.weather.OpenMeteoEnsembleClient.Batch;
import com.projeto.mapi.service.weather.OpenMeteoEnsembleClient.HourStats;
import com.projeto.mapi.service.weather.OpenMeteoEnsembleService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Ensembles do Open-Meteo (V56). A API não guarda rodadas passadas: o histórico para 2027 só existe se for gravado agora.
 * As-of conservador: {@code issued_before_utc} = instante da coleta. Resposta igual à última (mesmo SHA-256) não gera
 * linhas. Uma requisição por vez, com pausa. Falha de um modelo não impede os outros.
 */
@Service
@Slf4j
public class OpenMeteoEnsembleServiceImpl implements OpenMeteoEnsembleService {

    static final String SOURCE = "OPEN_METEO_ENSEMBLE";
    static final String PARSER_VERSION = "open-meteo-ensemble/1";
    static final String RULE_VERSION = "rain-v2-ensembles/1";
    static final int FORECAST_DAYS = 3;
    static final int KEEP_HOURS = 48;

    private final OpenMeteoEnsembleClient client;
    private final OpenMeteoEnsembleRepository repo;
    private final FloodPointRepository points;
    private final IngestionRunRepository runs;
    private final IngestionProperties ingestionProps;
    private final ObjectMapper mapper;
    private final Clock clock;
    private final List<String> models;
    private final long pauseMs;

    public OpenMeteoEnsembleServiceImpl(OpenMeteoEnsembleClient client, OpenMeteoEnsembleRepository repo,
                                        FloodPointRepository points, IngestionRunRepository runs,
                                        IngestionProperties ingestionProps, ObjectMapper mapper, Clock clock,
                                        @Value("${app.open-meteo-ensemble.models:ecmwf_ifs025_ensemble,ecmwf_aifs025_ensemble,ncep_gefs025}") List<String> models,
                                        @Value("${app.open-meteo-ensemble.pause-ms:2000}") long pauseMs) {
        this.client = client;
        this.repo = repo;
        this.points = points;
        this.runs = runs;
        this.ingestionProps = ingestionProps;
        this.mapper = mapper;
        this.clock = clock;
        this.models = models;
        this.pauseMs = pauseMs;
    }

    @Override
    public int collectLive() {
        UUID runId = UUID.randomUUID();
        Instant started = clock.instant().truncatedTo(ChronoUnit.MICROS);
        ObjectNode params = mapper.createObjectNode();
        params.putPOJO("models", models);
        runs.create(runId, SOURCE, IngestionKind.LIVE.name(), IngestionMode.REFETCH.name(), null, null,
                ingestionProps.getCodeVersion(), PARSER_VERSION, RULE_VERSION, started, null, params);
        RunCounters c = new RunCounters();
        List<String> errors = new ArrayList<>();
        int inserted = 0;
        List<FloodPoint> active = points.findByActiveTrue();
        for (String model : models) {
            for (FloodPoint p : active) {
                try {
                    inserted += collectOne(p, model, c);
                } catch (RuntimeException e) {
                    errors.add(p.getSlug() + "/" + model + ": " + e.getMessage());
                    log.warn("Ensemble do Open-Meteo {} {}: {}", p.getSlug(), model, e.toString());
                }
            }
        }
        int total = models.size() * active.size();
        String status = errors.isEmpty() ? "OK" : errors.size() < total ? "PARTIAL" : "FAILED";
        c.addObsInserted(inserted);
        runs.finish(runId, status, clock.instant().truncatedTo(ChronoUnit.MICROS), c,
                errors.isEmpty() ? null : String.join("; ", errors), params);
        return inserted;
    }

    int collectOne(FloodPoint p, String model, RunCounters c) {
        pause();
        Batch b = client.fetch(p.getLatitude(), p.getLongitude(), model, FORECAST_DAYS);
        Instant issued = clock.instant().truncatedTo(ChronoUnit.SECONDS);
        c.addFetched(b.hours().size());
        if (b.rawHash().equals(repo.lastHash(p.getId(), model))) {
            c.addRawUnchanged(1);
            return 0;                                                   // mesma rodada já gravada
        }
        List<HourStats> ahead = b.hours().stream()
                .filter(h -> h.hourEndUtc().isAfter(issued)
                        && !h.hourEndUtc().isAfter(issued.plus(Duration.ofHours(KEEP_HOURS))))
                .toList();
        return repo.insertAll(p.getId(), model, ahead, issued, b.gridLat(), b.gridLon(), b.rawHash());
    }

    private void pause() {
        try {
            Thread.sleep(Math.max(0, pauseMs));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public List<Map<String, Object>> summary() {
        return repo.summary().stream().map(repo::asMap).toList();
    }
}
