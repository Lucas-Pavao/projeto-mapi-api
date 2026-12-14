# 0048 — Rodadas avulsas do ECMWF IFS 9 km (Single Runs API) desde março de 2024

- Status: proposto
- Data: 2026-12-12
- Decisores: Claude (autor), Lucas (ok para a migração e o implante em 12/12/2026; janela de 16 h em 13/12/2026)
- Tarefa: Onda 20, fase 5 (backfill da Single Runs API)

## Contexto

O rain_v2 precisa saber o que o IFS previa em cada instante t, só com a rodada já publicada até t. O que o MAPi tem
hoje não basta:
- o histórico da V42 (`previous_dayN`) traz o valor previsto N × 24 h antes, sem a rodada de 6 em 6 h;
- a rodada ao vivo (`run`) só existe desde 22/11/2026.

A Single Runs API do Open-Meteo devolve uma rodada inteira pelo instante de início (`&run=`). O IFS HRES 9 km está no
arquivo desde 14/03/2024, 4 rodadas por dia (fonte: https://open-meteo.com/en/docs/single-runs-api, lida em
2026-12-12). Conferido numa chamada real em 2026-12-12:
- uma requisição com os 5 pontos ativos volta com um objeto por ponto, na ordem, em UTC, com precipitação e CAPE;
- a hora 0 da rodada vem sem chuva;
- rodada fora do arquivo volta com HTTP 400 e o motivo "The requested model run is not available".
- Os 5 pontos caem em 3 células da grade: Ibura e Imbiribeira na mesma, CIN e Derby na mesma, e Jaboatão sozinho
  (fonte: `src/test/resources/open-meteo-single-runs/ifs-5pontos-2025060106.json`).

**Atraso de publicação do ecmwf_ifs**, medido pelo meta.json em 22 rodadas, de 22/11 a 12/12/2026: mínimo de 5h59,
mediana de 6h09, p90 de 6h40 e máximo de 6h55. Fonte:
`SELECT percentile_disc(array[0,0.5,0.9,1]) WITHIN GROUP (ORDER BY issued_before_utc - run_init_utc) FROM (SELECT
DISTINCT run_init_utc, issued_before_utc FROM open_meteo_model_hour WHERE model = 'ecmwf_ifs' AND product = 'run') x`.

**Duas quebras de série** (fonte: https://www.ecmwf.int/en/forecasts/documentation-and-support/changes-ecmwf-model,
lida em 2026-12-12):
- o ciclo 49r1 entrou em operação em 12/11/2024. A documentação do Open-Meteo diz que as rodadas desde 14/03/2024 são
  hindcasts do 49r1. Até 12/11/2024, portanto, o valor é uma reconstrução, e não a previsão que estava no ar (o 48r1);
- o ciclo 50r1 entrou em 12/05/2026; no arquivo, a partir da rodada das 06 UTC.

## Opções consideradas

### A — Pontos ativos na tabela da V42, com o produto `single_run`

A chave da tabela já separa emissão e validade, e já há colunas para o início da rodada e a célula da grade. Custo:
4.016 rodadas × 5 pontos ≈ 20 mil chamadas, cerca de 4 dias dentro do limite diário do plano gratuito do Open-Meteo
(10 mil chamadas por dia, cada ponto conta como uma chamada).

### B — Grade 3 × 3 em volta de cada ponto

Daria o contexto espacial (chuva deslocada uma célula). Custo: 9 vezes as chamadas (cerca de 180 mil, umas 3 semanas
de todo o limite diário). Exige também uma coluna de célula na chave de uma tabela de 1,15 milhão de linhas, que a
coleta ao vivo usa. Fica para depois.

### C — Script fora da API

Quebra o padrão das fontes: sem bruto com SHA-256 em `raw_observation`, sem `ingestion_run` e sem ficar retomável no
implante.

## Decisão

Opção A.

- **Produto `single_run` em `open_meteo_model_hour`** (V57). A checagem do produto é trocada por uma mais larga;
  nenhuma linha muda.
- **Publicação:** `issued_before_utc = run_init_utc + 8 h`. É o maior atraso medido (6h55) com folga, e a mesma
  margem da V42.
- **Horas guardadas:** as 16 depois da publicação, ou seja, `hour_end_utc` em (início + 8 h, início + 24 h] (V58).
  - Elas cobrem as 4 h à frente de qualquer instante até a rodada seguinte ser publicada, 12 h depois. Isso vale
    para o começo do arquivo, que só tem as rodadas de 00Z e 12Z, e para uma rodada faltando no período de 6 em 6 h.
  - A V57 guardava 12 horas (até início + 20 h). Elas não cobriam os instantes de 17Z a 19Z e de 05Z a 07Z quando a
    rodada seguinte vinha 12 h depois (`docs/extratos/single-runs-ifs.md`, seção 3). A V58 apaga as rodadas OK para
    que sejam pedidas de novo com 25 horas (0 a 24). O custo por rodada não muda: uma requisição com os 5 pontos.
- **Controle:** a tabela `open_meteo_single_run` deixa a carga retomável, com uma linha por rodada pedida (`OK` ou
  `INDISPONIVEL`).
  - Rodada `INDISPONIVEL` conferida menos de 48 h depois do início é pedida de novo.
  - Falha de rede ou de limite encerra a volta sem registrar a rodada.
- **Ritmo:** uma volta por hora, no `taskExecutor`.
  - Uma coordenada por célula da grade, desde 13/12/2026: os 5 pontos caem em 3 células, e cada coordenada conta como
    uma chamada. A célula de cada ponto vem da rodada avulsa mais nova gravada; ponto sem célula conhecida é pedido
    sozinho. Antes, eram 5 coordenadas por rodada.
    - Conferido em 13/12/2026, em 3.392 horas de cada par: Ibura e Imbiribeira, e CIN e Derby, têm chuva e CAPE iguais
      em todas (junção de `open_meteo_model_hour` consigo mesma por rodada, hora e célula).
  - Até 120 rodadas por volta, com 28 s entre as requisições: 3 × 120 × 24 = 8.640 chamadas por dia, dentro das 10.000
    do plano gratuito. A volta (~56 min) precisa caber na hora do agendador. Ajustável por
    `OPEN_METEO_SINGLE_RUNS_MAX_PER_PASS` e `OPEN_METEO_SINGLE_RUNS_PAUSE_MS`.
  - Ritmos anteriores: 45 rodadas e 75 s (5.400 chamadas por dia) até 13/12/2026; depois 60 rodadas e 55 s pelo
    compose (7.200 por dia).
  - A ordem é: rodadas das últimas 48 h, da mais nova para a mais antiga; depois as antigas que faltam, em ordem.
  - Terminada a carga, a mesma volta segue pegando as rodadas novas.
- **Bruto:** cada resposta vai inteira para `raw_observation`, com SHA-256 (fonte `OPEN_METEO_FORECAST`, chave
  `single_run|ecmwf_ifs|<início>`).
- As duas quebras de série entram em `source_series_break`.
- O dado não entra em modelo, alerta nem tela. O uso como entrada é da fase 7, com o pré-registro do rain_v2.

## Consequências

- Esperado, se o arquivo estiver completo: 4.016 rodadas e cerca de 321 mil linhas (4.016 × 5 pontos × 16 horas). O
  relatório da carga, com rodadas por mês, lacunas e atraso, fica em `docs/extratos/single-runs-ifs.md`.
  - Resultado (14/12/2026): 3.728 rodadas OK e 298.240 linhas. As 293 restantes estão fora do arquivo: são as de 06Z e
    18Z de 14/03 a 09/08/2024.
- A comparação do rain_v2 com o IFS bruto precisa separar três trechos: até 12/11/2024 (hindcast), de lá até
  12/05/2026 (49r1) e depois (50r1).
- Pontos na mesma célula recebem a mesma previsão: o IFS não distingue Ibura de Imbiribeira.
- A carga ocupa cerca de 86% do limite diário do Open-Meteo enquanto durar. As coletas ao vivo pedem bem
  menos:
  - modelos por ponto: no máximo 95 respostas por dia de 05/12 a 12/12/2026 (respostas gravadas em `raw_observation`,
    fonte `OPEN_METEO_FORECAST`, contadas por dia);
  - ensembles: 15 requisições por volta (3 modelos × 5 pontos), 8 voltas por dia, ou seja 120 por dia, pela
    configuração em `application.yml`.

  Não conferi se o Open-Meteo conta uma chamada de ensemble como mais de uma.

## Condições que reabririam a decisão

- A fase 6 ou 7 mostrar ganho com contexto espacial: aí entra a grade 3 × 3 (opção B), com uma migração própria.
- O Open-Meteo recusar chamadas por limite: aí se reduz `max-runs-per-pass` ou se aumenta `pause-ms`.
