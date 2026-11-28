package com.projeto.mapi.repository.analise;

import com.projeto.mapi.dto.StationAccumulationDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Array;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;

/**
 * Leituras para a reprodução de eventos reais (ADR 0034). Só leitura. A chuva vem só da PED (CEMADEN_PED), a série
 * histórica: a coleta ao vivo (CEMADEN) só existe desde 08/11/2026 e, somada à PED na mesma estação, contaria em dobro.
 */
@Repository
@RequiredArgsConstructor
public class SimulacaoRepository {

    static final String HAV_M = "6371000 * 2 * asin(sqrt(power(sin(radians(o.geocoded_lat - p.latitude) / 2), 2) "
            + "+ cos(radians(p.latitude)) * cos(radians(o.geocoded_lat)) * power(sin(radians(o.geocoded_lon - p.longitude) / 2), 2)))";

    private final JdbcTemplate jdbc;

    private static OffsetDateTime utc(Instant i) {
        return OffsetDateTime.ofInstant(i, ZoneOffset.UTC);
    }

    /** Relatos da Defesa Civil a até {@code raioM} de um ponto ativo, por dia local. */
    public record RelatoDia(String slug, String nome, LocalDate dia, int relatos, double maisPertoM) {}

    public List<RelatoDia> relatosPorDia(double raioM) {
        return jdbc.query("""
                SELECT slug, name, dia, count(*) AS n, min(dist) AS d FROM (
                    SELECT p.slug, p.name, (o.occurred_from AT TIME ZONE 'America/Recife')::date AS dia, %s AS dist
                    FROM flood_occurrence o JOIN flood_points p ON p.active IS TRUE
                    WHERE o.geocoded_lat IS NOT NULL AND o.geocoded_lon IS NOT NULL) x
                WHERE dist <= ?
                GROUP BY slug, name, dia ORDER BY dia, slug
                """.formatted(HAV_M), (rs, i) -> new RelatoDia(rs.getString(1), rs.getString(2), rs.getDate(3).toLocalDate(),
                rs.getInt(4), rs.getDouble(5)), raioM);
    }

    /**
     * Chuva medida por ponto e dia local: o maior total diário entre as estações a até 5 km ({@code near}), e o maior entre
     * as que cobriram pelo menos 95% do dia (série completa do dia).
     */
    public record ChuvaDia(String slug, LocalDate dia, Double mm, Double mmCompleto) {}

    public List<ChuvaDia> chuvaDiaria(Instant from, Instant to) {
        return jdbc.query("""
                WITH s AS (
                    SELECT canonical_id, ((ts_utc - interval '1 second') AT TIME ZONE 'America/Recife')::date AS dia,
                           sum(value) AS mm, sum(extract(epoch FROM ts_utc - interval_start_utc)) / 86400.0 AS cobertura
                    FROM canonical_rain_block_v
                    WHERE source = 'CEMADEN_PED' AND ts_utc > ? AND ts_utc <= ?
                    GROUP BY 1, 2)
                SELECT n.slug, s.dia, max(s.mm), max(s.mm) FILTER (WHERE s.cobertura >= 0.95)
                FROM s JOIN point_rain_neighbors_v n ON n.canonical_id = s.canonical_id AND n.near
                GROUP BY 1, 2 ORDER BY 2, 1
                """, (rs, i) -> new ChuvaDia(rs.getString(1), rs.getDate(2).toLocalDate(),
                rs.getObject(3) == null ? null : rs.getDouble(3), rs.getObject(4) == null ? null : rs.getDouble(4)),
                utc(from), utc(to));
    }

    /** Primeiro e último bloco com chuva (>= 0,2 mm) nas estações a até 5 km dos pontos dados, na janela. */
    public Instant[] janelaDeChuva(List<String> slugs, Instant from, Instant to) {
        if (slugs.isEmpty()) return new Instant[]{null, null};
        return jdbc.query("""
                SELECT min(b.ts_utc), max(b.ts_utc) FROM canonical_rain_block_v b
                JOIN point_rain_neighbors_v n ON n.canonical_id = b.canonical_id AND n.near AND n.slug = ANY (?)
                WHERE b.source = 'CEMADEN_PED' AND b.ts_utc > ? AND b.ts_utc <= ? AND b.value >= 0.2
                """, rs -> {
            rs.next();
            Timestamp a = rs.getTimestamp(1), b = rs.getTimestamp(2);
            return new Instant[]{a == null ? null : a.toInstant(), b == null ? null : b.toInstant()};
        }, (Object) slugs.toArray(String[]::new), utc(from), utc(to));
    }

    /** Acumulados medidos por estação canônica terminando em {@code t} (o mesmo formato da camada de chuva do mapa). */
    public List<StationAccumulationDTO> sensoresEm(Instant t) {
        return jdbc.query("""
                SELECT c.canonical_id, c.name, c.municipality, c.lat, c.lon, c.aliases, max(b.ts_utc),
                       sum(b.value) FILTER (WHERE b.ts_utc > ?::timestamptz - interval '1 hour'),
                       sum(b.value) FILTER (WHERE b.ts_utc > ?::timestamptz - interval '3 hours'),
                       sum(b.value) FILTER (WHERE b.ts_utc > ?::timestamptz - interval '6 hours'),
                       sum(b.value) FILTER (WHERE b.ts_utc > ?::timestamptz - interval '12 hours'),
                       sum(b.value)
                FROM station_canonical_v c
                JOIN canonical_rain_block_v b ON b.canonical_id = c.canonical_id AND b.source = 'CEMADEN_PED'
                     AND b.ts_utc > ?::timestamptz - interval '24 hours' AND b.ts_utc <= ?::timestamptz
                WHERE c.lat IS NOT NULL
                GROUP BY c.canonical_id, c.name, c.municipality, c.lat, c.lon, c.aliases
                ORDER BY c.canonical_id
                """, (rs, i) -> {
            Array al = rs.getArray(6);
            List<String> aliases = al == null ? List.of() : Arrays.asList((String[]) al.getArray());
            Double a1 = num(rs, 8), a3 = num(rs, 9), a6 = num(rs, 10), a12 = num(rs, 11), a24 = num(rs, 12);
            boolean any = a1 != null || a3 != null || a6 != null || a12 != null || a24 != null;
            return new StationAccumulationDTO(rs.getString(1), rs.getString(1), rs.getString(2), rs.getString(3),
                    num(rs, 4), num(rs, 5), aliases, any ? "OK" : "NO_DATA",
                    rs.getTimestamp(7) == null ? null : rs.getTimestamp(7).toInstant(), a1, a3, a6, a12, a24, null, null, null, null);
        }, utc(t), utc(t), utc(t), utc(t), utc(t), utc(t));
    }

    private static Double num(java.sql.ResultSet rs, int i) throws java.sql.SQLException {
        Object o = rs.getObject(i);
        return o == null ? null : Math.round(((Number) o).doubleValue() * 100.0) / 100.0;
    }
}
