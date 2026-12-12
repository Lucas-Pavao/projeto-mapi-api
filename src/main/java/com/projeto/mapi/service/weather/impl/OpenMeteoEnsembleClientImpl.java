package com.projeto.mapi.service.weather.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projeto.mapi.config.ExternalRestClientFactory;
import com.projeto.mapi.service.ingestion.Hashing;
import com.projeto.mapi.service.weather.OpenMeteoEnsembleClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class OpenMeteoEnsembleClientImpl implements OpenMeteoEnsembleClient {

    /** "precipitation" (controle) e "precipitation_memberNN". Com um modelo só, a API não põe sufixo de modelo. */
    static final Pattern MEMBER = Pattern.compile("^precipitation(_member\\d+)?$");

    private final RestClient api;
    private final ObjectMapper mapper;

    public OpenMeteoEnsembleClientImpl(
            @Value("${app.open-meteo-ensemble.api-url:https://ensemble-api.open-meteo.com/v1}") String url,
            ExternalRestClientFactory http, ObjectMapper mapper) {
        this.api = http.builder("open-meteo").baseUrl(url).build();
        this.mapper = mapper;
    }

    @Override
    public Batch fetch(double lat, double lon, String model, int forecastDays) {
        String body = api.get().uri(u -> u.path("/ensemble").queryParam("latitude", lat).queryParam("longitude", lon)
                        .queryParam("hourly", "precipitation").queryParam("models", model)
                        .queryParam("forecast_days", forecastDays).queryParam("timezone", "UTC").build())
                .retrieve().body(String.class);
        return parse(body);
    }

    Batch parse(String body) {
        try {
            JsonNode root = mapper.readTree(body);
            if (root.path("error").asBoolean(false)) {
                throw new IllegalStateException("Open-Meteo recusou: " + root.path("reason").asText());
            }
            if (root.path("utc_offset_seconds").asInt(-1) != 0) {
                throw new IllegalStateException("Open-Meteo respondeu fora de UTC");
            }
            JsonNode hourly = root.path("hourly");
            JsonNode time = hourly.path("time");
            List<JsonNode> members = new ArrayList<>();
            for (Iterator<String> it = hourly.fieldNames(); it.hasNext(); ) {
                String f = it.next();
                if (MEMBER.matcher(f).matches()) members.add(hourly.get(f));
            }
            if (members.isEmpty()) throw new IllegalStateException("Open-Meteo sem membros de precipitation");
            List<HourStats> hours = new ArrayList<>();
            for (int i = 0; i < time.size(); i++) {
                final int idx = i;
                double[] v = members.stream().map(m -> m.get(idx)).filter(n -> n != null && !n.isNull())
                        .mapToDouble(JsonNode::asDouble).toArray();
                if (v.length == 0) continue;                                    // hora sem membro: não vira linha (nem zero)
                Instant end = LocalDateTime.parse(time.get(i).asText()).toInstant(ZoneOffset.UTC);
                hours.add(stats(end, v));
            }
            return new Batch(Hashing.sha256(body),
                    root.path("latitude").isNumber() ? root.path("latitude").asDouble() : null,
                    root.path("longitude").isNumber() ? root.path("longitude").asDouble() : null, hours);
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Resposta do Open-Meteo ilegível: " + e.getMessage(), e);
        }
    }

    static HourStats stats(Instant end, double[] v) {
        double[] s = v.clone();
        Arrays.sort(s);
        int n = s.length;
        double sum = 0;
        int ge1 = 0, ge5 = 0, ge10 = 0;
        for (double x : s) {
            sum += x;
            if (x >= 1) ge1++;
            if (x >= 5) ge5++;
            if (x >= 10) ge10++;
        }
        return new HourStats(end, n, sum / n, quantile(s, 0.1), quantile(s, 0.5), quantile(s, 0.9), s[n - 1],
                (double) ge1 / n, (double) ge5 / n, (double) ge10 / n);
    }

    /** Quantil com interpolação linear entre as posições (tipo 7, o padrão do numpy). */
    static double quantile(double[] sorted, double q) {
        if (sorted.length == 1) return sorted[0];
        double pos = q * (sorted.length - 1);
        int lo = (int) Math.floor(pos);
        int hi = Math.min(lo + 1, sorted.length - 1);
        return sorted[lo] + (pos - lo) * (sorted[hi] - sorted[lo]);
    }
}
