#!/usr/bin/env bash
# Onda 21: extração SÓ DE LEITURA para a conciliação da tabela de 5 anos (fase 2) e para a causa das lacunas do feed
# ao vivo do Cemaden (fase 3). Não grava no banco, não reinicia container. Rodar na pasta MAPI do notebook do Lucas:
#   bash projeto-mapi-api/scripts/onda21/extrair.sh [pasta de saída]   (padrão: exports/onda21)
# Saída: CSVs com gzip, logs filtrados, dois instantâneos do espelho da APAC e SHA256SUMS.txt.
set -euo pipefail
OUT="${1:-exports/onda21}"
mkdir -p "$OUT"
PSQL=(docker exec -i mapi-db psql -U mapi_user -d mapi_db -v ON_ERROR_STOP=1 -X -q)
copy() {  # copy <arquivo> <select>
  echo ">> $1"
  "${PSQL[@]}" -c "\\copy ($2) TO STDOUT WITH CSV HEADER" | gzip -n > "$OUT/$1.csv.gz"
}

# ---------------------------------------------------------------- fase 2: série de Ibura (mesmas consultas da rota)
copy ibura_mp_hourly "SELECT p.hour_end_utc, p.value, p.station_id, p.station_distance_m
  FROM point_rain_hourly_mp p JOIN flood_points f ON f.id = p.flood_point_id
  WHERE f.slug = 'AV_RECIFE_IBURA' AND p.rule_version = 'chuva-ponto-mp-v1' AND p.hour_end_utc >= '2021-08-27'
  ORDER BY 1"
copy ibura_blocks "WITH b AS (
    SELECT n.canonical_id, n.lat, n.lon, n.km, cb.source, cb.station_id, cb.ts_utc, cb.interval_start_utc, cb.value,
           lag(cb.ts_utc) OVER (PARTITION BY n.canonical_id ORDER BY cb.ts_utc) AS prev_ts
    FROM point_rain_neighbors_v n
    JOIN canonical_rain_block_v cb ON cb.canonical_id = n.canonical_id
    JOIN flood_points f ON f.id = n.flood_point_id
    WHERE f.slug = 'AV_RECIFE_IBURA' AND n.km <= 11.0 AND cb.ts_utc > '2021-08-27')
  SELECT * FROM b ORDER BY ts_utc, canonical_id"
copy ibura_month_status "SELECT DISTINCT a.canonical_id, c.month_start_utc, c.status
  FROM station_month_check c JOIN station_alias a ON a.source = c.source AND a.station_id = c.station_id
  WHERE c.month_start_utc >= '2021-07-01' ORDER BY 1, 2"

# ---------------------------------------------------------------- fase 3: feed ao vivo (CEMADEN) x PED, desde 01/11/2026
copy feed_leituras "SELECT source, station_id, ts_utc, value FROM observation_current
  WHERE variable = 'precipitation' AND source IN ('CEMADEN', 'CEMADEN_PED') AND ts_utc >= '2026-11-01' ORDER BY 1, 2, 3"
copy feed_alias "SELECT * FROM station_alias WHERE source IN ('CEMADEN', 'CEMADEN_PED')"
copy feed_estacoes "SELECT source, station_id, name, lat, lon FROM station WHERE source IN ('CEMADEN', 'CEMADEN_PED')"
copy feed_runs "SELECT id, source, kind, started_at, finished_at, status, fetched, batch_deduped, raw_inserted,
  raw_unchanged, valid, interval_start, interval_end FROM ingestion_run
  WHERE source IN ('CEMADEN', 'CEMADEN_PED', 'APAC_METEO24H') AND started_at >= '2026-11-01' ORDER BY started_at"
copy feed_quarentena "SELECT r.source, date_trunc('day', q.quarantined_at) AS dia, q.reason, count(*) AS n
  FROM ingestion_quarantine q JOIN ingestion_run r ON r.id = q.run_id
  WHERE r.source IN ('CEMADEN', 'CEMADEN_PED') AND q.quarantined_at >= '2026-11-01' GROUP BY 1, 2, 3 ORDER BY 1, 2, 3"
copy feed_live_qc_drop "SELECT canonical_id, ts_utc, mm, reason, first_seen_at FROM live_qc_drop
  WHERE ts_utc >= '2026-11-01' ORDER BY 2, 1"

# logs do coletor (só os do APAC/Cemaden e de suspensão/retomada da JVM)
echo ">> logs"
docker logs --since 2026-11-01T00:00:00 --timestamps mapi-api 2>&1 \
  | grep -E 'APAC/Cemaden|apac-cemaden|CEMADEN|Cemaden|429|Too Many|timeout|Timeout|indisponível' \
  | gzip -n > "$OUT/logs_mapi_api.txt.gz" || true
docker inspect mapi-api --format '{{.State.StartedAt}} {{.RestartCount}}' > "$OUT/mapi_api_inicio.txt"
journalctl --since 2026-11-01 -o short-iso 2>/dev/null | grep -Ei 'suspend|resume|sleep|wake|hibernat|shutdown|boot' \
  | gzip -n > "$OUT/journal_suspensao.txt.gz" || true
last -x -F 2>/dev/null | head -400 > "$OUT/last_boot.txt" || true

# espelho da APAC agora e 10 min depois, com o banco no mesmo instante (o espelho guarda ~24 h)
for k in 1 2; do
  echo ">> espelho $k"
  date -u +%Y-%m-%dT%H:%M:%SZ > "$OUT/espelho_${k}_instante.txt"
  curl -s --max-time 60 "http://dados.apac.pe.gov.br:41120/cemaden/" | gzip -n > "$OUT/espelho_${k}.json.gz" || true
  copy "banco_ao_vivo_${k}" "SELECT station_id, ts_utc, value FROM observation_current
    WHERE variable = 'precipitation' AND source = 'CEMADEN' AND ts_utc >= now() - interval '30 hours' ORDER BY 1, 2"
  [ "$k" = 1 ] && sleep 600
done

(cd "$OUT" && sha256sum ./* > SHA256SUMS.txt)
echo "ok: $OUT"
