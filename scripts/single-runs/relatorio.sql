-- Relatório da carga das rodadas avulsas do ECMWF IFS 9 km (V57, ADR 0048). Só SELECT.
-- Uso: docker exec -i mapi-db psql -U mapi_user -d mapi_db < scripts/single-runs/relatorio.sql

\echo '1. Rodadas por mês: esperadas (00, 06, 12 e 18 UTC desde 14/03/2024 até a última já publicada), OK, fora do arquivo e ainda não pedidas'
WITH esperadas AS (
    SELECT g AS run_init_utc
    FROM generate_series(timestamptz '2024-03-14 00:00+00',
                         to_timestamp(floor(extract(epoch FROM now() - interval '8 hours') / 21600) * 21600),
                         interval '6 hours') g)
SELECT to_char(e.run_init_utc AT TIME ZONE 'UTC', 'YYYY-MM') AS mes,
       count(*) AS esperadas,
       count(*) FILTER (WHERE s.status = 'OK') AS ok,
       count(*) FILTER (WHERE s.status = 'INDISPONIVEL') AS fora_do_arquivo,
       count(*) FILTER (WHERE s.status IS NULL) AS nao_pedidas
FROM esperadas e
LEFT JOIN open_meteo_single_run s ON s.model = 'ecmwf_ifs' AND s.run_init_utc = e.run_init_utc
GROUP BY 1 ORDER BY 1;

\echo '2. Rodadas fora do arquivo (lacunas)'
SELECT run_init_utc, checked_at, reason FROM open_meteo_single_run
WHERE model = 'ecmwf_ifs' AND status = 'INDISPONIVEL' ORDER BY run_init_utc;

\echo '3. Linhas por rodada OK (esperado: 16 horas x pontos ativos; 12 nas gravadas antes da V58) e linhas na tabela'
SELECT rows_inserted, count(*) AS rodadas FROM open_meteo_single_run
WHERE model = 'ecmwf_ifs' AND status = 'OK' GROUP BY 1 ORDER BY 1;
SELECT count(*) AS linhas, count(DISTINCT run_init_utc) AS rodadas, count(DISTINCT flood_point_id) AS pontos,
       count(DISTINCT (grid_lat, grid_lon)) AS celulas, min(hour_end_utc), max(hour_end_utc)
FROM open_meteo_model_hour WHERE model = 'ecmwf_ifs' AND product = 'single_run';

\echo '4. Atraso de publicação do ecmwf_ifs pelo meta.json (rodada ao vivo da V42): mínimo, mediana, p90, máximo'
SELECT count(*) AS rodadas, min(run_init_utc), max(run_init_utc),
       percentile_disc(array[0, 0.5, 0.9, 1]) WITHIN GROUP (ORDER BY issued_before_utc - run_init_utc) AS atraso
FROM (SELECT DISTINCT run_init_utc, issued_before_utc FROM open_meteo_model_hour
      WHERE model = 'ecmwf_ifs' AND product = 'run' AND run_init_utc IS NOT NULL) x;

\echo '5. Voltas da carga'
SELECT started_at, finished_at, status, fetched, obs_inserted, params ->> 'requested' AS pedidas, params ->> 'ok' AS ok,
       params ->> 'unavailable' AS fora, params ->> 'pending' AS faltavam, left(coalesce(error_summary, '-'), 120) AS erro
FROM ingestion_run WHERE source = 'OPEN_METEO_FORECAST' AND params ->> 'product' = 'single_run'
ORDER BY started_at DESC LIMIT 10;
