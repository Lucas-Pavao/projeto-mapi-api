-- V56 — Ensembles do Open-Meteo gravados ao vivo (plano do rain_v2, dezembro de 2026). Só adição.
-- Motivo: a Ensemble API do Open-Meteo não guarda rodadas passadas. Sem gravar desde agora, não haverá histórico de
-- ensemble para treinar em 2027.
-- Uma linha por ponto, modelo, hora válida e instante de coleta. Guarda o resumo dos membros, não cada membro
-- (51 membros x 72 h x 5 pontos x 3 modelos x 4 coletas/dia ocupariam ~2 GB/ano só de bruto; o disco está apertado).
-- issued_before_utc = instante da coleta: a previsão com certeza já estava publicada ali (as-of conservador).
-- É PREVISÃO, não medição. Fonte: Open-Meteo Ensemble API (ECMWF, NOAA), CC BY 4.0.

CREATE TABLE open_meteo_ensemble_hour (
    flood_point_id    BIGINT           NOT NULL REFERENCES flood_points (id),
    model             VARCHAR(40)      NOT NULL,
    hour_end_utc      TIMESTAMPTZ      NOT NULL,
    issued_before_utc TIMESTAMPTZ      NOT NULL,
    n_members         INTEGER          NOT NULL CHECK (n_members > 0),
    mean_mm           DOUBLE PRECISION NOT NULL,
    p10_mm            DOUBLE PRECISION NOT NULL,
    p50_mm            DOUBLE PRECISION NOT NULL,
    p90_mm            DOUBLE PRECISION NOT NULL,
    max_mm            DOUBLE PRECISION NOT NULL,
    frac_ge_1mm       DOUBLE PRECISION NOT NULL,
    frac_ge_5mm       DOUBLE PRECISION NOT NULL,
    frac_ge_10mm      DOUBLE PRECISION NOT NULL,
    grid_lat          DOUBLE PRECISION,
    grid_lon          DOUBLE PRECISION,
    raw_hash          CHAR(64)         NOT NULL,
    fetched_at        TIMESTAMPTZ      NOT NULL DEFAULT now(),
    PRIMARY KEY (flood_point_id, model, hour_end_utc, issued_before_utc)
);
CREATE INDEX idx_om_ens_issued ON open_meteo_ensemble_hour (model, issued_before_utc DESC);

-- max_age_minutes = 480 (8 h): as rodadas saem de 6 em 6 h e a coleta roda a cada 3 h. A idade é a da coleta com linha
-- nova mais antiga entre os modelos (um modelo parado dispara o alarme mesmo com os outros em dia).
INSERT INTO source_registry (source, source_tz, verification_state, max_age_minutes, note)
VALUES ('OPEN_METEO_ENSEMBLE', 'UTC', 'DECLARED', 480,
        'Ensembles do Open-Meteo (ensemble-api, timezone=UTC pedido na consulta). Resumo dos membros por hora em open_meteo_ensemble_hour. É PREVISÃO, não medição. Só ao vivo: a API não guarda rodadas passadas.')
ON CONFLICT (source) DO NOTHING;
