package com.projeto.mapi.service.weather.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projeto.mapi.config.ExternalRestClientFactory;
import com.projeto.mapi.service.ingestion.Hashing;
import com.projeto.mapi.service.weather.OpenMeteoModelClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class OpenMeteoModelClientImpl implements OpenMeteoModelClient {

    /** Nome do modelo na API de previsão -> nome no meta.json ({@code /data/<nome>/static/meta.json}). */
    static final Map<String, String> META_NAME = Map.of(
            "ecmwf_ifs", "ecmwf_ifs",
            "ecmwf_ifs025", "ecmwf_ifs025",
            "icon_global", "dwd_icon",
            // ICON na grade nativa: o que o DWD mantém depois de 30/11/2026 (https://open-meteo.com/en/docs/dwd-api, 22/11/2026)
            "dwd_icon_global_native", "dwd_icon_global_native",
            "gfs_seamless", "ncep_gfs013");

    /** Formato do parâmetro run da Single Runs API: ISO 8601 sem segundos, em UTC. */
    static final DateTimeFormatter RUN_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm").withZone(ZoneOffset.UTC);

    private final RestClient forecast;
    private final RestClient previous;
    private final RestClient singleRuns;
    private final ObjectMapper mapper;

    public OpenMeteoModelClientImpl(
            @Value("${app.weather.api-url:https://api.open-meteo.com/v1}") String forecastUrl,
            @Value("${app.weather.previous-runs-url:https://previous-runs-api.open-meteo.com/v1}") String previousUrl,
            @Value("${app.open-meteo-single-runs.api-url:https://single-runs-api.open-meteo.com/v1}") String singleRunsUrl,
            ExternalRestClientFactory http, ObjectMapper mapper) {
        this.forecast = http.builder("open-meteo").baseUrl(forecastUrl).build();
        this.previous = http.builder("open-meteo-archive").baseUrl(previousUrl).build();
        this.singleRuns = http.builder("open-meteo-archive").baseUrl(singleRunsUrl).build();
        this.mapper = mapper;
    }

    @Override
    public Optional<RunMeta> runMeta(String model) {
        String meta = META_NAME.get(model);
        if (meta == null) return Optional.empty();
        // meta.json fica fora de /v1: https://api.open-meteo.com/data/<modelo>/static/meta.json
        String body = forecast.get().uri(u -> u.replacePath("/data/" + meta + "/static/meta.json").build())
                .retrieve().body(String.class);
        try {
            JsonNode n = mapper.readTree(body);
            long init = n.path("last_run_initialisation_time").asLong(0);
            long avail = n.path("last_run_availability_time").asLong(0);
            if (init <= 0 || avail <= 0) throw new IllegalStateException("meta.json sem instante da rodada: " + model);
            return Optional.of(new RunMeta(Instant.ofEpochSecond(init), Instant.ofEpochSecond(avail)));
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("meta.json ilegível (" + model + "): " + e.getMessage(), e);
        }
    }

    @Override
    public Batch liveRun(double lat, double lon, String model) {
        String body = forecast.get().uri(u -> u.path("/forecast").queryParam("latitude", lat).queryParam("longitude", lon)
                        .queryParam("hourly", "precipitation,cape").queryParam("models", model)
                        .queryParam("forecast_days", 3).queryParam("timezone", "UTC").build())
                .retrieve().body(String.class);
        return parse(body, "precipitation", "cape");
    }

    @Override
    public Map<Integer, Batch> previousRuns(double lat, double lon, String model, LocalDate start, LocalDate end,
                                            List<Integer> leads, boolean withCape) {
        List<String> vars = new ArrayList<>();
        for (int n : leads) {
            vars.add("precipitation_previous_day" + n);
            if (withCape) vars.add("cape_previous_day" + n);
        }
        String body = previous.get().uri(u -> u.path("/forecast").queryParam("latitude", lat).queryParam("longitude", lon)
                        .queryParam("hourly", String.join(",", vars)).queryParam("models", model)
                        .queryParam("start_date", start).queryParam("end_date", end).queryParam("timezone", "UTC").build())
                .retrieve().body(String.class);
        Map<Integer, Batch> out = new LinkedHashMap<>();
        for (int n : leads) {
            out.put(n, parse(body, "precipitation_previous_day" + n, withCape ? "cape_previous_day" + n : null));
        }
        return out;
    }

    @Override
    public SingleRun singleRun(double[] lats, double[] lons, String model, Instant runInit, int forecastHours) {
        String lat = join(lats);
        String lon = join(lons);
        String run = RUN_FORMAT.format(runInit);
        return singleRuns.get().uri(u -> u.path("/forecast").queryParam("latitude", lat).queryParam("longitude", lon)
                        .queryParam("hourly", "precipitation,cape").queryParam("models", model).queryParam("run", run)
                        .queryParam("forecast_hours", forecastHours).queryParam("timezone", "UTC").build())
                .exchange((req, res) -> {
                    String body = new String(res.getBody().readAllBytes(), StandardCharsets.UTF_8);
                    return parseSingleRun(res.getStatusCode().value(), body, lats.length);
                });
    }

    /**
     * 200: um objeto por ponto (lista quando há mais de um). 400 com "not available": rodada fora do arquivo. Qualquer
     * outra resposta é falha (a carga para e tenta de novo na próxima volta).
     */
    SingleRun parseSingleRun(int status, String body, int nPoints) {
        String hash = Hashing.sha256(body);
        if (status == 400) {
            String reason = reasonOf(body);
            if (reason != null && reason.contains("not available")) return new SingleRun(false, reason, body, hash, List.of());
            throw new IllegalStateException("Single Runs API recusou: " + (reason == null ? body : reason));
        }
        if (status != 200) throw new IllegalStateException("Single Runs API respondeu HTTP " + status);
        try {
            JsonNode root = mapper.readTree(body);
            List<JsonNode> nodes = new ArrayList<>();
            if (root.isArray()) root.forEach(nodes::add);
            else nodes.add(root);
            if (nodes.size() != nPoints) {
                throw new IllegalStateException("Single Runs API devolveu " + nodes.size() + " pontos para " + nPoints);
            }
            List<Batch> out = new ArrayList<>();
            for (JsonNode n : nodes) out.add(parseNode(n, body, hash, "precipitation", "cape"));
            return new SingleRun(true, null, body, hash, out);
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Resposta da Single Runs API ilegível: " + e.getMessage(), e);
        }
    }

    private String reasonOf(String body) {
        try {
            JsonNode n = mapper.readTree(body);
            return n.path("error").asBoolean(false) ? n.path("reason").asText(null) : null;
        } catch (Exception e) {
            return null;
        }
    }

    private static String join(double[] v) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < v.length; i++) b.append(i == 0 ? "" : ",").append(v[i]);
        return b.toString();
    }

    Batch parse(String body, String precipVar, String capeVar) {
        try {
            return parseNode(mapper.readTree(body), body, Hashing.sha256(body), precipVar, capeVar);
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Resposta do Open-Meteo ilegível: " + e.getMessage(), e);
        }
    }

    private Batch parseNode(JsonNode root, String body, String hash, String precipVar, String capeVar) {
        try {
            if (root.path("error").asBoolean(false)) {
                throw new IllegalStateException("Open-Meteo recusou: " + root.path("reason").asText());
            }
            if (root.path("utc_offset_seconds").asInt(-1) != 0) {
                throw new IllegalStateException("Open-Meteo respondeu fora de UTC");
            }
            JsonNode time = root.path("hourly").path("time");
            JsonNode p = root.path("hourly").path(precipVar);
            JsonNode c = capeVar == null ? null : root.path("hourly").path(capeVar);
            if (!p.isArray()) throw new IllegalStateException("Open-Meteo sem a variável " + precipVar);
            List<Hour> hours = new ArrayList<>();
            for (int i = 0; i < time.size(); i++) {
                Instant end = LocalDateTime.parse(time.get(i).asText()).toInstant(ZoneOffset.UTC);
                hours.add(new Hour(end, num(p.get(i)), c == null ? null : num(c.get(i))));
            }
            return new Batch(body, hash,
                    root.path("latitude").isNumber() ? root.path("latitude").asDouble() : null,
                    root.path("longitude").isNumber() ? root.path("longitude").asDouble() : null, hours);
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Resposta do Open-Meteo ilegível: " + e.getMessage(), e);
        }
    }

    /** Valor ausente na origem fica ausente (nunca zero). */
    private static Double num(JsonNode n) {
        return n == null || n.isNull() ? null : n.asDouble();
    }
}
