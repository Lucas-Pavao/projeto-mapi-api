-- V54 — Arquivo dos feeds "Dados Vivos" do CKAN do Recife (onda 18; docs/extratos/ckan-dados-vivos.md).
-- Só adição. Uma linha por (recurso, conteúdo): o mesmo CSV visto de novo só atualiza last_seen_at e times_seen.
-- Em 05/12/2026 os três feeds estavam parados (156 em 23/01/2025, SEDEC em 29/03/2023, vistorias em 25/10/2021): a tabela
-- serve para guardar o conteúdo se a EMPREL voltar a atualizar, já que o portal promete só o dia atual.
-- Licença: ODbL (package_show do conjunto "demandas-dos-cidadaos-e-servicos-dados-vivos-recife").

CREATE TABLE ckan_live_snapshot (
    resource_id         VARCHAR(60)  NOT NULL,
    sha256              CHAR(64)     NOT NULL,
    resource_name       VARCHAR(200),
    first_seen_at       TIMESTAMPTZ  NOT NULL,
    last_seen_at        TIMESTAMPTZ  NOT NULL,
    times_seen          INTEGER      NOT NULL DEFAULT 1,
    size_bytes          INTEGER      NOT NULL,
    line_count          INTEGER      NOT NULL,
    ckan_last_modified  VARCHAR(40),
    content             BYTEA        NOT NULL,
    PRIMARY KEY (resource_id, sha256)
);

CREATE INDEX ckan_live_snapshot_seen ON ckan_live_snapshot (resource_id, last_seen_at DESC);
