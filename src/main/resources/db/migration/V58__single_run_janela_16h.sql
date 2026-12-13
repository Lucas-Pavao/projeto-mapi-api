-- V58 — Janela das rodadas avulsas do IFS 9 km passa de 12 h para 16 h (onda 20, fase 5; ADR 0048, decisão do Lucas em
-- 13/12/2026).
-- Motivo: até pelo menos 06/2024 o arquivo da Single Runs API só tem as rodadas de 00Z e 12Z. Com a janela de 12 h
-- (início + 8 h a início + 20 h), os instantes de 17Z a 19Z e de 05Z a 07Z ficam sem as 4 horas à frente
-- (docs/extratos/single-runs-ifs.md, seção 3). A janela de 16 h vai até início + 24 h.
-- As respostas já gravadas pediram só 21 horas (0 a 20), então o bruto não tem as horas novas: as rodadas OK voltam a
-- ser pedidas. As INDISPONIVEL ficam como estão (a resposta não depende da janela).
-- Só apaga dado derivado da carga avulsa; o bruto em raw_observation fica.
DELETE FROM open_meteo_model_hour WHERE product = 'single_run';
DELETE FROM open_meteo_single_run WHERE status = 'OK';
