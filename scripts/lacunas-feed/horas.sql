-- Onda 21, fase 3: lacunas do feed ao vivo do Cemaden (source CEMADEN, via APAC) desde 08/11/2026.
-- Uma linha por (hora UTC, estação PED da RMR com leitura PED na hora): tem leitura ao vivo? a api estava no ar?
-- "No ar" = a api fez algo na hora: ciclo do alerta (alert_point_cycle) ou execução de coleta de qualquer fonte
-- (ingestion_run.started_at). Hora sem nenhum dos dois = api parada (notebook desligado ou suspenso).
-- Saída CSV em stdout. Só leitura.
WITH horas AS (
    SELECT generate_series('2026-11-08 01:00+00'::timestamptz, date_trunc('hour', now()), '1 hour') AS h
), vivo_api AS (
    SELECT date_trunc('hour', evaluated_at) + interval '1 hour' AS h FROM alert_point_cycle
    WHERE evaluated_at >= '2026-11-08'
    UNION
    SELECT date_trunc('hour', started_at) + interval '1 hour' FROM ingestion_run WHERE started_at >= '2026-11-08'
), ped AS (
    SELECT station_id, date_trunc('hour', ts_utc - interval '1 second') + interval '1 hour' AS h, count(*) n, sum(value) mm
    FROM observation_current WHERE source = 'CEMADEN_PED' AND variable = 'precipitation' AND ts_utc > '2026-11-08'
    GROUP BY 1, 2
), live AS (
    SELECT station_id, date_trunc('hour', ts_utc - interval '1 second') + interval '1 hour' AS h, count(*) n, sum(value) mm,
           min(r.ingested_at) AS primeira_ingestao
    FROM observation_current oc
    LEFT JOIN LATERAL (SELECT ro.ingested_at FROM raw_observation ro WHERE ro.content_hash = oc.raw_hash
                       AND ro.source = oc.source ORDER BY ro.ingested_at LIMIT 1) r ON true
    WHERE oc.source = 'CEMADEN' AND oc.variable = 'precipitation' AND oc.ts_utc > '2026-11-08'
    GROUP BY 1, 2
)
SELECT p.h AS hora_fim_utc, p.station_id, p.n AS n_ped, round(p.mm::numeric, 2) AS mm_ped,
       COALESCE(l.n, 0) AS n_vivo, round(l.mm::numeric, 2) AS mm_vivo,
       (v.h IS NOT NULL) AS api_no_ar, l.primeira_ingestao
FROM ped p
JOIN horas USING (h)
LEFT JOIN live l ON l.station_id = p.station_id AND l.h = p.h
LEFT JOIN vivo_api v ON v.h = p.h
WHERE p.station_id IN (SELECT station_id FROM observation_current WHERE source = 'CEMADEN' AND ts_utc > '2026-11-08' GROUP BY 1)
ORDER BY 1, 2;
