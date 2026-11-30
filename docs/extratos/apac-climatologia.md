# Extrato — Climatologia da APAC (bloco A da apresentação de 08/12/2026)

Conferido em 30/11/2026, 22h36 a 22h50 UTC. Brutos e SHA-256 em `../apac-climatologia/2026-11-30/` (`SHA256SUMS`), fora do
repositório, como o arquivo do radar.

## 1. O que o endereço devolve

- `http://dados.apac.pe.gov.br:41120/climatologia/` é uma página HTML, o "Gerador de Mapas Acumulados"
  (`raiz.bin`, SHA-256 `2a877f2e…5003`; `last-modified` 26/01/2026).
- O formulário pede data inicial, data final (no máximo 365 ou 366 dias), "Filtragem" e "Shape" (Mesorregião, Microrregião,
  Município, Bacias).
- O script chama `proxy.php?endpoint=<produto>/&DataInicial=AAAAMMDD&DataFinal=AAAAMMDD&Shape=...&Filtragem=...`.
  Os produtos são `acumulado_mensal`, `anomalia_mensal`, `grafico_mensal` e `tabela_mensal`.
- **Tudo volta como PNG** (`content-type: image/png`). Não há JSON nem CSV. O `tabela_mensal` é uma imagem de
  3.510 × 1.782 px com as colunas Microrregião, Acumulado (mm), Climatologia (mm), Anomalia (mm) e Desvio relativo (%).
- `proxy.php` sem parâmetro responde "Endpoint não especificado.".

## 2. Os campos

| Item | O que se viu | Fonte |
|---|---|---|
| Unidade | mm | cabeçalho da tabela |
| Recorte | **19 microrregiões de Pernambuco**, sempre. Com `Shape=Município` a tabela veio igual, por microrregião | `tabela_mensal_1a15_mun.png` |
| Postos | **nenhum**. Não há normal por posto nem coordenadas | tabelas |
| Climatologia de um intervalo | é a normal do mês, sem proporção pelos dias: Recife, 1 a 15/11 = 29,2 mm; 1 a 30/11 = 29,1 mm | `tabela_mensal_1a15_mun.png`, `tabela_202611.png` |
| Período das normais | **não informado** `[sem fonte]` | página e tabelas |
| Termo de uso | **não encontrado** na página `[sem fonte]` | `raiz.bin` |
| Acumulado de novembro (até 30/11), microrregião Recife | 3,8 mm | `tabela_202611.png` |

Postos a até 5 km dos 5 pontos: não se aplica, porque a fonte não tem postos. Os 5 pontos ficam na microrregião do Recife
(IBGE 26017, que inclui Recife e Jaboatão dos Guararapes).

## 3. Normal mensal transcrita (mm)

Transcrição manual da coluna "Climatologia (mm)" das 12 tabelas mensais (dez/2025 a nov/2026), uma consulta por mês, em
sequência. Tabela `apac_climatology_monthly` (V53).

| Microrregião | Jan | Fev | Mar | Abr | Mai | Jun | Jul | Ago | Set | Out | Nov | Dez | Ano |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Recife | 92,9 | 95,9 | 153,9 | 225,5 | 265,9 | 357,7 | 275,3 | 160,5 | 80,9 | 38,8 | 29,1 | 55,2 | 1.831,6 |
| Suape | 105,4 | 109,9 | 180,4 | 267,9 | 276,7 | 355,5 | 295,4 | 183,4 | 82,6 | 50,5 | 29,9 | 53,0 | 1.990,6 |

Conferência:

- O total anual do Recife (1.831,6 mm) fica abaixo da normal de 2.155,5 mm usada antes, que é de um posto.
- Ele fica dentro da faixa das médias anuais da nossa série da estação mais próxima, 1.778 a 2.084 mm (backfill de 30/11).
- Uma média de área ser menor que a de um posto litorâneo é esperado, mas não foi verificado com fonte.

## 4. Como o MAPi usa

- **Endpoint:** `GET /api/pontos/{slug}/chuva-do-mes`.
- **Chuva do mês:** é a chuva do mês local até a última hora fechada, pela série da estação mais próxima.
  - Fica **nula** se algum dia do mês não tem nenhuma hora com valor.
  - As horas sem valor aparecem como "N de M horas".
- **Normal:** é a da microrregião, com o rótulo "APAC, normal mensal da microrregião ... período não informado".
- **Fora do alerta:** a normal não entra em alerta nenhum.

## 5. Desvio do pedido

O pedido era "normal do mês (APAC, posto Y)" e uma tabela por posto. Como a fonte só tem microrregião, a tabela e o card usam
microrregião. O PARE do pedido ("se não houver normal mensal de precipitação") não se aplica, porque a normal mensal existe.

## 6. Auditoria da transcrição

- Os recortes das linhas Recife e Suape das 12 tabelas, usados na transcrição, estão em `apac-climatologia-transcricao.png`.
- Os SHA-256 dos PNG brutos estão em `apac-climatologia-SHA256SUMS`.
- O teste `PointMonthRainIntegrationTest.normaisTranscritasFecham` confere a soma anual do Recife (1.831,6 mm).
