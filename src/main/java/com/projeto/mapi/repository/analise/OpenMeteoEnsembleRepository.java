package com.projeto.mapi.repository.analise;

import com.projeto.mapi.service.weather.OpenMeteoEnsembleClient.HourStats;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Resumo dos ensembles do Open-Meteo (V55). Só INSERT (ON CONFLICT DO NOTHING) e SELECT: nada é sobrescrito. */
@Repository
@RequiredArgsConstructor
public class OpenMeteoEnsembleRepository {

    public record Summary(String model, long rows, long points, Instant firstHour, Instant lastHour, Instant lastIssued) {}

    private final JdbcTemplate jdbc;

    private static OffsetDateTime utc(Instant i) {
        return i == null ? null : OffsetDateTime.ofInstant(i, ZoneOffset.UTC);
    }

    public int insertAll(long floodPointId, String model, List<HourStats> hours, Instant issuedBefore,
                         Double gridLat, Double gridLon, String rawHash) {
        List<Object[]> args = new ArrayList<>();
        for (HourStats h : hours) {
            args.add(new Object[]{floodPointId, model, utc(h.hourEndUtc()), utc(issuedBefore), h.nMembers(), h.meanMm(),
                    h.p10Mm(), h.p50Mm(), h.p90Mm(), h.maxMm(), h.fracGe1(), h.fracGe5(), h.fracGe10(), gridLat, gridLon,
                    rawHash});
        }
        if (args.isEmpty()) return 0;
        int[] r = jdbc.batchUpdate("""
                INSERT INTO open_meteo_ensemble_hour (flood_point_id, model, hour_end_utc, issued_before_utc, n_members,
                    mean_mm, p10_mm, p50_mm, p90_mm, max_mm, frac_ge_1mm, frac_ge_5mm, frac_ge_10mm, grid_lat, grid_lon,
                    raw_hash)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT DO NOTHING
                """, args);
        int n = 0;
        for (int x : r) n += Math.max(0, x);
        return n;
    }

    /** SHA-256 da última resposta gravada do ponto/modelo: resposta igual não gera linhas novas. */
    public String lastHash(long floodPointId, String model) {
        List<String> h = jdbc.queryForList("""
                SELECT raw_hash FROM open_meteo_ensemble_hour WHERE flood_point_id = ? AND model = ?
                ORDER BY issued_before_utc DESC LIMIT 1
                """, String.class, floodPointId, model);
        return h.isEmpty() ? null : h.get(0);
    }

    public List<Summary> summary() {
        return jdbc.query("""
                SELECT model, count(*), count(DISTINCT flood_point_id), min(hour_end_utc), max(hour_end_utc),
                       max(issued_before_utc)
                FROM open_meteo_ensemble_hour GROUP BY model ORDER BY model
                """, (rs, i) -> new Summary(rs.getString(1), rs.getLong(2), rs.getLong(3), ts(rs.getTimestamp(4)),
                ts(rs.getTimestamp(5)), ts(rs.getTimestamp(6))));
    }

    private static Instant ts(Timestamp t) {
        return t == null ? null : t.toInstant();
    }

    public Map<String, Object> asMap(Summary s) {
        return Map.of("model", s.model(), "rows", s.rows(), "points", s.points(), "firstHour", s.firstHour(),
                "lastHour", s.lastHour(), "lastIssued", s.lastIssued());
    }
}
