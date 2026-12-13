# Extrato — Radares do STAC do INPE sobre Ibura

Onda 20, fase 2 do plano do rain_v2. Consulta em 2026-12-12. **Só metadados: nada foi baixado.**

## 1. O catálogo

- Endereço: `https://data.inpe.br/bdc/stac/v1/`. Há uma coleção de radar só: `br-weather-radar-cappi-1`
  ("Brazilian Weather Radar Network - CAPPI"). A extensão temporal declarada vai de 2020-01-01 a 2026-12-12 15:00 UTC.
- Ativos por item:

  | Ativo | Formato | Tamanho de um item | Desde |
  |---|---|---|---|
  | `cappi15l` | NetCDF | 1,55 MB (Maceió, 2020-05-02 23:50); 0,38 MB (Maceió, 2025-05-15 00:00) | 2020 |
  | `cappi3km` | NetCDF | 1,01 MB (Maceió, 2025-05-15 00:00) | 2025 |
  | `thumbnail` | PNG | 19 a 40 KB | 2020 |

  (fonte: campo `bdc:size` dos itens `cemaden_maceio_202005022350` e `cemaden_maceio_202505150000`). O nome `cappi15l`
  sugere um CAPPI de 1,5 km, mas o catálogo não diz isso. Conferir no NetCDF na fase R3.
- **Catálogo em construção:** os itens consultados foram criados em 18/11 e 24/11/2026 (campo `created`). Os buracos
  abaixo podem ser preenchidos depois.
- **A geometria do item não serve para dizer se um ponto está coberto.** O STAC devolve Natal para o ponto de Ibura,
  mas Ibura fica a 251 km do radar, fora dos 250 km de alcance (seção 4). A geometria parece ser o retângulo do bbox,
  e não o círculo do alcance. Por isso a cobertura abaixo é decidida pela distância.
- O servidor só anuncia busca por GET. O `pystac-client` avisa e segue.

## 2. Radares e instituições, por ano

Itens cuja geometria contém o ponto de Ibura (−8,12; −34,94). As contagens a 50 e a 100 km a leste são idênticas.

| Radar | Instituição | 2020 | 2021 | 2022 | 2023 | 2024 | 2025 | 2026 (até 12/12) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| Maceió | Cemaden | 32.268 | 0 | 7 | 1 | 2 | 280 | 4.150 |
| Natal | Cemaden | 25.535 | 0 | 0 | 0 | 0 | 0 | 4.588 |
| Quixeramobim | Funceme | 0 | 0 | 0 | 0 | 0 | 0 | 0 |

(fonte: `scripts/radar-stac/contagem_por_radar.py`, saída `scripts/radar-stac/saida/contagem_por_radar_20261212.csv`,
contagem `numberMatched` do servidor). Quixeramobim só aparece no retângulo amplo do `stac_inpe.py`
(`scripts/radar-stac/saida/stac_inpe_20261212.csv`): a área dele não chega a Ibura.

## 3. Frequência

| Período | Maceió | Natal |
|---|---|---|
| jan–jul e dez/2020 | 10 min; em março, 4.381 itens de 4.464 possíveis (98%) | 10 min, de fim de fevereiro a julho e em dezembro |
| ago–nov/2020 | nada | nada |
| 2021 | nada | nada |
| 2022–2024 | 10 itens soltos | nada |
| fev/2025–mai/2026 | **1 item por dia**: 379 de 415 às 00:00 UTC | nada |
| jun–out/2026 | nada | nada |
| desde 11/11/2026 | 10 min, quase em tempo real: 57 a 144 itens por dia | 10 min: 119 a 144 itens por dia, na maior parte dos dias |

Mais dois detalhes, nos dois radares:
- buraco de 04/12 a 06/12/2026;
- de 30/11 a 02/12, mais de 144 itens por dia (até 449 em Maceió e 511 em Natal): itens repetidos ou reprocessados, a
  conferir.

(fonte: mesmo script; contagem por mês e por dia no CSV; horários da amostra de 2025-2026 no terminal.)

## 4. Distância e altura do feixe

Suposições:
- posição do radar = centro do bbox dos itens;
- **elevação mais baixa de 0,5°** e feixe de 1,0° (base 0,0°, topo 1,0°);
- Terra 4/3;
- alturas medidas acima da antena.

Tudo isso deve ser conferido no NetCDF na fase R3.

| Radar | Ponto | Distância (km) | Base (km) | Centro (km) | Topo (km) | Dentro do alcance? |
|---|---|---:|---:|---:|---:|---|
| Maceió (−9,530; −35,769; alcance ≈ 250 km) | Ibura | 181 | 1,9 | 3,5 | 5,1 | sim |
| Maceió | 50 km a leste | 211 | 2,6 | 4,5 | 6,3 | sim |
| Maceió | 100 km a leste | 247 | 3,6 | 5,7 | 7,9 | sim, na borda |
| Natal (−5,886; −35,258; alcance ≈ 250 km) | Ibura | 251 | 3,7 | 5,9 | 8,1 | não |
| Natal | 50 km a leste | 263 | 4,1 | 6,3 | 8,6 | não |
| Natal | 100 km a leste | 283 | 4,7 | 7,2 | 9,6 | não |
| Quixeramobim (−5,038; −39,294; alcance ≈ 398 km) | Ibura | 590 | 20,5 | 25,6 | 30,8 | não |

(fonte: `scripts/radar-stac/altura_feixe.py`, com os bbox dos itens de 2020-05-02.)

Comparação: o radar da APAC em Chã Grande (−8,19; −35,464; `docs/extratos/radar-apac.md`), que não está no catálogo
do INPE, fica a 58 km de Ibura. Com as mesmas suposições, o centro do feixe passa a 0,7 km.

Em Ibura, o feixe de Maceió olha a chuva de 2 a 5 km de altura. Parte da chuva da quadra na costa leste do Nordeste
vem de nuvens rasas, e o radar pode ver só o topo delas ou não vê-las
[sem fonte: medir na R3 com os pluviômetros].

## 5. Veredito

| Radar | Treino | Validação | Por quê |
|---|---|---|---|
| **Maceió (Cemaden)** | não | **sim, só validação** | O treino do rain_v2 (14/03/2024 a 30/09/2025) não tem nenhum dado de 10 min: 2 itens em 2024 e 1 por dia em 2025. Há 10 min em 2020 (jan–jul e dez) e desde 11/11/2026: dá para testar a utilidade com os pluviômetros de 2020 (o banco tem 40 estações do Cemaden PED com dado antes de 2021) e acompanhar a quadra de 2027, se o fluxo continuar. Feixe alto sobre Ibura (centro a 3,5 km). |
| Natal (Cemaden) | não | não | Ibura fica fora do alcance (251 km), e o feixe passaria de 3,7 km. |
| Quixeramobim (Funceme) | não | não | 590 km. |

(fonte das 40 estações: `SELECT source, min(ts_utc), max(ts_utc), count(DISTINCT station_id) FROM observation_current
WHERE variable ILIKE 'precip%' AND ts_utc < '2021-01-01' GROUP BY source`, banco `mapi_db`, 2026-12-12. Essa consulta
não filtra por distância de Ibura; o filtro de 40 km entra na R3.)

**Para a fase R3:** existe radar útil, mas só para validação. O teste de utilidade da R3 usaria Maceió em 2020 e desde
11/11/2026. Antes de baixar, considerar o tamanho. Com 1,55 MB por item (seção 1), 2020 daria cerca de 50 GB
(32.268 × 1,55 MB), e o disco estava a 95% em 17/11 (`docs/extratos/radar-apac.md`). Uma alternativa é baixar só os
dias dos eventos.

## 6. Condições que mudariam o veredito

- O INPE preencher 2021–2025 a 10 min. Como o catálogo está em construção, rodar de novo o `contagem_por_radar.py` uma
  vez por mês.
- O NetCDF mostrar uma elevação mais baixa que 0,5°, ou um CAPPI que não use a elevação mais baixa sobre Ibura.

## 7. Como reproduzir

```bash
pip install pystac-client
python scripts/radar-stac/stac_inpe.py             # retângulo amplo, amostra de 15 dias por ano
python scripts/radar-stac/contagem_por_radar.py    # contagem por radar, ano, mês e dia (~5 min)
python scripts/radar-stac/altura_feixe.py          # distância e altura do feixe (sem internet)
```
