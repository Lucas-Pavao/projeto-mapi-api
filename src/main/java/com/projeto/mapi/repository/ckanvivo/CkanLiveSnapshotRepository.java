package com.projeto.mapi.repository.ckanvivo;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/** Conteúdos dos feeds "Dados Vivos" (V54). Nada é apagado; o mesmo conteúdo só conta mais uma visita. */
@Repository
@RequiredArgsConstructor
public class CkanLiveSnapshotRepository {

    public record Snapshot(String resourceId, String sha256, String name, Instant seenAt, int sizeBytes, int lineCount,
                           String ckanLastModified, byte[] content) {}

    private final JdbcTemplate jdbc;

    /** Grava o conteúdo; devolve true se é novo para o recurso. */
    public boolean upsert(Snapshot s) {
        OffsetDateTime at = OffsetDateTime.ofInstant(s.seenAt(), ZoneOffset.UTC);
        Boolean inserted = jdbc.queryForObject("""
                INSERT INTO ckan_live_snapshot (resource_id, sha256, resource_name, first_seen_at, last_seen_at, times_seen,
                                                size_bytes, line_count, ckan_last_modified, content)
                VALUES (?, ?, ?, ?, ?, 1, ?, ?, ?, ?)
                ON CONFLICT (resource_id, sha256) DO UPDATE SET
                    last_seen_at = EXCLUDED.last_seen_at, times_seen = ckan_live_snapshot.times_seen + 1,
                    ckan_last_modified = EXCLUDED.ckan_last_modified
                RETURNING (xmax = 0)
                """, Boolean.class, s.resourceId(), s.sha256(), s.name(), at, at, s.sizeBytes(), s.lineCount(),
                s.ckanLastModified(), s.content());
        return Boolean.TRUE.equals(inserted);
    }
}
