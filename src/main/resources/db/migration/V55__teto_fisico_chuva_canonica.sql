-- Teto físico na série canônica de chuva (validação de 2026-12-10).
--
-- O limite de faixa da ingestão (variable_catalog.max_value = 300 mm, em base horária) é aplicado ao valor de cada
-- leitura, qualquer que seja a janela dela. Um bloco de 10 min com 242,7 mm (CEMADEN 260960003A, Bonsucesso/Olinda,
-- 2026-12-09 12:20 local, valor enviado pela própria fonte) passou como OK e virou 323,6 mm numa hora da série
-- canônica. Era o único caso em todo o histórico (consulta de 2026-12-10): nenhum bloco de 10 min tem entre 30 e 50 mm.
--
-- A observação fica como está (o bruto é append-only); só as views canônicas deixam de usá-la:
--   * bloco: sai quando a taxa (valor / janela, com janela mínima de 10 min) passa do máximo do catálogo;
--   * hora:  sai quando o total da hora passa do máximo do catálogo (a hora fica como lacuna, não como zero).
-- O pico isolado plausível (10 mm ou mais com as vizinhas secas) continua com a regra espacial do ADR 0022.

CREATE OR REPLACE VIEW canonical_rain_block_v AS
SELECT a.canonical_id, o.source, o.station_id, o.ts_utc, o.interval_start_utc, o.value
FROM observation_current o
JOIN station_alias a ON a.source = o.source AND a.station_id = o.station_id
WHERE o.variable = 'precipitation' AND o.value IS NOT NULL
  AND o.value * 3600.0 / GREATEST(extract(epoch FROM o.ts_utc - o.interval_start_utc), 600.0)
      <= (SELECT max_value FROM variable_catalog WHERE variable = 'precipitation')
  AND (o.source = 'CEMADEN_PED'
       OR (o.source = 'CEMADEN' AND NOT EXISTS (
            SELECT 1 FROM observation_current p
            JOIN station_alias pa ON pa.source = p.source AND pa.station_id = p.station_id
            WHERE pa.canonical_id = a.canonical_id AND p.source = 'CEMADEN_PED' AND p.variable = 'precipitation'
              AND p.value IS NOT NULL
              AND p.ts_utc >  time_bucket('1 hour', o.ts_utc - interval '1 microsecond')
              AND p.ts_utc <= time_bucket('1 hour', o.ts_utc - interval '1 microsecond') + interval '1 hour')));

CREATE OR REPLACE VIEW canonical_rain_hourly_v AS
SELECT DISTINCT ON (a.canonical_id, h.hour_end_utc)
       a.canonical_id, h.hour_end_utc, h.value, h.source, h.station_id, h.n_readings, h.blocks_covered_min
FROM observation_hourly_v h
JOIN station_alias a ON a.source = h.source AND a.station_id = h.station_id
WHERE h.variable = 'precipitation' AND h.value IS NOT NULL
  AND h.value <= (SELECT max_value FROM variable_catalog WHERE variable = 'precipitation')
ORDER BY a.canonical_id, h.hour_end_utc, (h.source = 'CEMADEN_PED') DESC, h.station_id;
