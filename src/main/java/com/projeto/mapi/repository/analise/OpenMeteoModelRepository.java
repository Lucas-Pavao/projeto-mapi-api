package com.projeto.mapi.repository.analise;

import com.projeto.mapi.service.weather.OpenMeteoModelClient.Hour;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Rodadas do Open-Meteo por modelo (V42). Só INSERT (ON CONFLICT DO NOTHING) e SELECT: nada é sobrescrito. */
@Repository
@RequiredArgsConstructor
public class OpenMeteoModelRepository {

    public record Summary(String model, String product, long rows, Instant firstHour, Instant lastHour, Instant lastIssued) {}

    private final JdbcTemplate jdbc;

    private static OffsetDateTime utc(Instant i) {
        return i == null ? null : OffsetDateTime.ofInstant(i, ZoneOffset.UTC);
    }

    /** Grava as horas; {@code issuedBefore} dá o instante de publicação de cada hora. Devolve quantas eram novas. */
    public int insertAll(long floodPointId, String model, String product, List<Hour> hours, Function<Hour, Instant> issuedBefore,
                         Instant runInit, Double gridLat, Double gridLon, String rawHash) {
        List<Object[]> args = new ArrayList<>();
        for (Hour h : hours) {
            if (h.precipMm() == null && h.cape() == null) continue;   // hora sem valor: não vira linha (nem zero)
            args.add(new Object[]{floodPointId, model, product, utc(h.hourEndUtc()), utc(issuedBefore.apply(h)), utc(runInit),
                    h.precipMm(), h.cape(), gridLat, gridLon, rawHash});
        }
        if (args.isEmpty()) return 0;
        int[] r = jdbc.batchUpdate("""
                INSERT INTO open_meteo_model_hour (flood_point_id, model, product, hour_end_utc, issued_before_utc,
                    run_init_utc, precip_mm, cape, grid_lat, grid_lon, raw_hash)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT DO NOTHING
                """, args);
        int n = 0;
        for (int x : r) n += Math.max(0, x);
        return n;
    }

    /** Início da rodada mais nova já gravada para o modelo (rodada ao vivo). */
    public Instant lastRunInit(String model) {
        Timestamp t = jdbc.queryForObject("SELECT max(run_init_utc) FROM open_meteo_model_hour WHERE model = ? AND product = 'run'",
                Timestamp.class, model);
        return t == null ? null : t.toInstant();
    }

    /** Já há histórico do ponto/modelo/lead com hora válida em [from, to)? (carga retomável) */
    public boolean hasHistory(long floodPointId, String model, String product, Instant from, Instant to) {
        Integer n = jdbc.queryForObject("""
                SELECT count(*) FROM (SELECT 1 FROM open_meteo_model_hour WHERE flood_point_id = ? AND model = ? AND product = ?
                  AND hour_end_utc >= ? AND hour_end_utc < ? LIMIT 1) x
                """, Integer.class, floodPointId, model, product, utc(from), utc(to));
        return n != null && n > 0;
    }

    /** Rodada avulsa já pedida (V57): situação e quando foi conferida. */
    public record SingleRunStatus(Instant runInit, String status, Instant checkedAt) {}

    public Map<Instant, SingleRunStatus> singleRunStatus(String model) {
        Map<Instant, SingleRunStatus> out = new HashMap<>();
        jdbc.query("SELECT run_init_utc, status, checked_at FROM open_meteo_single_run WHERE model = ?", rs -> {
            Instant init = rs.getTimestamp(1).toInstant();
            out.put(init, new SingleRunStatus(init, rs.getString(2), rs.getTimestamp(3).toInstant()));
        }, model);
        return out;
    }

    /** Célula da grade de cada ponto na rodada avulsa mais nova gravada: ponto -> {lat, lon} da célula. */
    public Map<Long, double[]> singleRunCells(String model) {
        Map<Long, double[]> out = new HashMap<>();
        jdbc.query("""
                SELECT DISTINCT ON (flood_point_id) flood_point_id, grid_lat, grid_lon FROM open_meteo_model_hour
                WHERE product = 'single_run' AND model = ? AND grid_lat IS NOT NULL AND grid_lon IS NOT NULL
                ORDER BY flood_point_id, run_init_utc DESC
                """, rs -> {
            out.put(rs.getLong(1), new double[]{rs.getDouble(2), rs.getDouble(3)});
        }, model);
        return out;
    }

    /** Registra a rodada pedida. Uma rodada OK não volta a INDISPONIVEL; INDISPONIVEL pode virar OK numa nova conferência. */
    public void upsertSingleRun(String model, Instant runInit, String status, Instant issuedBefore, int points, int rows,
                                String reason, String rawHash, Instant checkedAt) {
        jdbc.update("""
                INSERT INTO open_meteo_single_run (model, run_init_utc, status, issued_before_utc, points, rows_inserted,
                    reason, raw_hash, checked_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (model, run_init_utc) DO UPDATE SET status = EXCLUDED.status, points = EXCLUDED.points,
                    rows_inserted = EXCLUDED.rows_inserted, reason = EXCLUDED.reason, raw_hash = EXCLUDED.raw_hash,
                    checked_at = EXCLUDED.checked_at
                WHERE open_meteo_single_run.status = 'INDISPONIVEL'
                """, model, utc(runInit), status, utc(issuedBefore), points, rows, reason, rawHash, utc(checkedAt));
    }

    public List<Summary> summary() {
        return jdbc.query("""
                SELECT model, product, count(*), min(hour_end_utc), max(hour_end_utc), max(issued_before_utc)
                FROM open_meteo_model_hour GROUP BY model, product ORDER BY model, product
                """, (rs, i) -> new Summary(rs.getString(1), rs.getString(2), rs.getLong(3), rs.getTimestamp(4).toInstant(),
                rs.getTimestamp(5).toInstant(), rs.getTimestamp(6).toInstant()));
    }

    public Map<String, Object> asMap(Summary s) {
        return Map.of("model", s.model(), "product", s.product(), "rows", s.rows(), "firstHour", s.firstHour(),
                "lastHour", s.lastHour(), "lastIssued", s.lastIssued());
    }
}
