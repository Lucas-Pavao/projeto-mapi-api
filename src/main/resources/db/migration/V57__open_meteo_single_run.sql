-- V57 — Rodadas avulsas do ECMWF IFS 9 km pela Single Runs API do Open-Meteo (onda 20, fase 5; ADR 0048). Só adição:
-- 1. O produto 'single_run' entra na checagem de open_meteo_model_hour. A checagem é trocada por uma mais larga; nenhuma
--    linha muda e a chave fica igual.
-- 2. Tabela de controle das rodadas: deixa a carga retomável e registra a rodada que o arquivo não tem.
-- 3. Duas quebras de série do ecmwf_ifs (ciclos do IFS).
-- É PREVISÃO, não medição. Fonte: Open-Meteo (ECMWF), CC BY 4.0.

-- single_run: rodada iniciada em run_init_utc, publicada até issued_before_utc = run_init_utc + 8 h (maior atraso do
-- meta.json do ecmwf_ifs em 22 rodadas de 22/11 a 12/12/2026: 6h55; margem até 8 h, a mesma da V42). Guarda as 12 horas
-- depois da publicação: hour_end_utc em (issued_before_utc, issued_before_utc + 12 h].
ALTER TABLE open_meteo_model_hour DROP CONSTRAINT open_meteo_model_hour_product_check;
ALTER TABLE open_meteo_model_hour ADD CONSTRAINT open_meteo_model_hour_product_check
    CHECK (product IN ('run', 'previous_day1', 'previous_day2', 'previous_day3', 'single_run'));

-- Uma linha por rodada pedida. OK = gravada; INDISPONIVEL = a API respondeu que a rodada não está no arquivo. Rodada
-- INDISPONIVEL conferida antes de 48 h depois do início é pedida de novo (pode só não ter chegado ao arquivo).
CREATE TABLE open_meteo_single_run (
    model             VARCHAR(40)  NOT NULL,
    run_init_utc      TIMESTAMPTZ  NOT NULL,
    status            VARCHAR(20)  NOT NULL CHECK (status IN ('OK', 'INDISPONIVEL')),
    issued_before_utc TIMESTAMPTZ  NOT NULL,
    points            INTEGER      NOT NULL,
    rows_inserted     INTEGER      NOT NULL,
    reason            TEXT,
    raw_hash          CHAR(64),
    checked_at        TIMESTAMPTZ  NOT NULL,
    PRIMARY KEY (model, run_init_utc)
);

INSERT INTO source_series_break (source, model, break_at, kind, description, evidence_url, evidence_accessed, affects) VALUES
('OPEN_METEO_FORECAST', 'ecmwf_ifs', '2024-11-12T00:00:00Z', 'MUDANCA_DE_MODELO',
 'O IFS Cycle 49r1 entra em operação em 12/11/2024. Na Single Runs API, as rodadas de 14/03/2024 até essa data são hindcasts do 49r1, refeitos depois: não são a previsão que estava no ar na época (era o 48r1).',
 'https://www.ecmwf.int/en/forecasts/documentation-and-support/changes-ecmwf-model', '2026-12-12', '{rain_v2}'),
('OPEN_METEO_FORECAST', 'ecmwf_ifs', '2026-05-12T06:00:00Z', 'MUDANCA_DE_MODELO',
 'O IFS Cycle 50r1 entra em operação em 12/05/2026; na Single Runs API, a partir da rodada das 06 UTC desse dia.',
 'https://open-meteo.com/en/docs/single-runs-api', '2026-12-12', '{rain_v2}');
