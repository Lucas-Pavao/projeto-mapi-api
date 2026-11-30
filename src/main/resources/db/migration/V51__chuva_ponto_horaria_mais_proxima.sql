-- V51 — Série horária da chuva do ponto pela estação válida mais próxima (ADR 0037; decisão do Lucas de 30/11/2026). Só adição.
-- A série do máximo (point_rain_hourly, ADR 0022) não é reescrita: a nova fica ao lado, na tabela dela, com a mesma forma.
-- O card de chuva medida, a Minha rua e os eventos passam a ler daqui; a previsão ao vivo, a exportação para a IA e as
-- entradas físicas (V27) continuam na tabela antiga até um re-treino (docs/extratos/consumidores-serie-horaria.md).
CREATE TABLE point_rain_hourly_mp (LIKE point_rain_hourly INCLUDING DEFAULTS INCLUDING CONSTRAINTS INCLUDING INDEXES);
ALTER TABLE point_rain_hourly_mp
    ADD CONSTRAINT point_rain_hourly_mp_point_fk FOREIGN KEY (flood_point_id) REFERENCES flood_points (id),
    ADD CONSTRAINT point_rain_hourly_mp_linkage_fk FOREIGN KEY (linkage_config_id) REFERENCES linkage_config (id);
COMMENT ON TABLE point_rain_hourly_mp IS 'Chuva horária do ponto pela estação válida mais próxima a até 5 km (ADR 0037, regra chuva-ponto-mp-v1)';

-- Acumulados da série nova: mesma conta da point_rain_accum_v (V25).
CREATE VIEW point_rain_accum_mp_v AS
SELECT p.flood_point_id, f.slug, p.rule_version, p.hour_end_utc, p.source, p.station_id, p.station_distance_m,
       p.n_valid, p.n_valid_with_value,
       p.value AS rain_1h_mm,
       CASE WHEN count(p.value) OVER w3  = 3  THEN sum(p.value) OVER w3  END AS rain_3h_mm,
       CASE WHEN count(p.value) OVER w6  = 6  THEN sum(p.value) OVER w6  END AS rain_6h_mm,
       CASE WHEN count(p.value) OVER w12 = 12 THEN sum(p.value) OVER w12 END AS rain_12h_mm,
       CASE WHEN count(p.value) OVER w24 = 24 THEN sum(p.value) OVER w24 END AS rain_24h_mm,
       count(p.value) OVER w3  AS rain_3h_n,
       count(p.value) OVER w6  AS rain_6h_n,
       count(p.value) OVER w12 AS rain_12h_n,
       count(p.value) OVER w24 AS rain_24h_n
FROM point_rain_hourly_mp p
JOIN flood_points f ON f.id = p.flood_point_id
WINDOW w3  AS (PARTITION BY p.flood_point_id, p.rule_version ORDER BY p.hour_end_utc ROWS BETWEEN 2 PRECEDING AND CURRENT ROW),
       w6  AS (PARTITION BY p.flood_point_id, p.rule_version ORDER BY p.hour_end_utc ROWS BETWEEN 5 PRECEDING AND CURRENT ROW),
       w12 AS (PARTITION BY p.flood_point_id, p.rule_version ORDER BY p.hour_end_utc ROWS BETWEEN 11 PRECEDING AND CURRENT ROW),
       w24 AS (PARTITION BY p.flood_point_id, p.rule_version ORDER BY p.hour_end_utc ROWS BETWEEN 23 PRECEDING AND CURRENT ROW);

-- Quebra de série datada: a chuva do ponto mostrada ao usuário muda de regra.
INSERT INTO source_series_break (source, model, break_at, kind, description, affects) VALUES
('CEMADEN_PED', 'chuva-ponto', '2026-11-30T17:12:38Z', 'MUDANCA_DE_METODO',
 'Chuva do ponto passa do maior valor entre as estações válidas a até 5 km (ADR 0022) para a estação válida mais próxima (ADR 0037). Alerta desde 30/11 17h12:38 UTC (alert_point_cycle.rain_method); card, Minha rua e eventos desde a V51.',
 '{alerta,card_chuva_medida,minha_rua,eventos_chuva}')
ON CONFLICT DO NOTHING;
