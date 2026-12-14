-- Onda 21, fase 4: frequência-base F para fechar o X da R-ACUM (emenda 2 ao pré-registro da regra só de chuva de 2027).
-- Conta DIAS locais distintos com ocorrência de alagamento do CKAN (Defesa Civil do Recife) por distância ao ponto de Ibura
-- (AV_RECIFE_IBURA, -8.107984, -34.927161). Só a contagem entra na emenda; as datas não escolhem nada. Só leitura.
WITH o AS (
    SELECT (occurred_from AT TIME ZONE 'America/Recife')::date AS d,
           ST_DistanceSphere(ST_MakePoint(geocoded_lon, geocoded_lat), ST_MakePoint(-34.927161, -8.107984)) AS m
    FROM flood_occurrence WHERE event_type = 'ALAGAMENTO' AND geocoded_lat IS NOT NULL
)
SELECT count(DISTINCT d) FILTER (WHERE m <= 500)  AS dias_500m,
       count(DISTINCT d) FILTER (WHERE m <= 1000) AS dias_1km,
       count(DISTINCT d) FILTER (WHERE m <= 2000) AS dias_2km,
       count(DISTINCT d)                          AS dias_recife,
       min(d) AS primeiro, max(d) AS ultimo
FROM o;
-- Resultado em 14/12/2026 (mapi_db local): 0 | 2 | 13 | 18 | 2021-05-13 | 2024-06-25 (225 ocorrências, todas geocodificadas).
