# 0041 — Controle de qualidade dos pluviômetros por leitura, com flags e fora do ar

- Status: proposto
- Data: 2026-12-12
- Decisores: Claude (autor), Lucas
- Tarefa: Onda 20, fase 4 (QC dos pluviômetros)

## Contexto

O alvo do rain_v2 é a chuva medida no ponto, por janela de 1 h, com o máximo de 10 min. Um pluviômetro com defeito
vira alvo errado. As checagens que já existem atuam em lugares diferentes:

| Checagem | Onde atua | Granularidade |
|---|---|---|
| Quarentena da ingestão (ADR 0021: bloco > 60 min, qualificador suspeito, fora da faixa) | não entra em `observation` | leitura |
| Teto de 300 mm/h (V55) | views canônicas | bloco e hora |
| Pico isolado (ADRs 0022 e 0028) | série servida e alerta ao vivo | hora |
| Checagem mensal (`StationMonthChecker`, ADR 0022) | série do ponto e alerta ao vivo (janela de 30 dias) | estação-mês |

Nenhuma delas deixa uma marca na leitura, e duas valem só na série servida. A fase 3 achou casos que nenhuma pega
inteiro: Imbiribeira em zero em 8 eventos em que Areias, a 2,7 km, marcou de 15 a 159 mm; Alberto Maia com 52 leituras
em 2023 (`docs/estudos/fuso-chuva/RESULTADO-FUSO-CHUVA.md`).

## Opções consideradas

### A — Tabela de flags no banco, preenchida pela API

Migração aditiva (`rain_qc_flag`), regras em Java e um job. A favor: a mesma regra serviria ao alerta ao vivo. Contra:
exige implante, e o plano da onda 20 só põe no ar o coletor de ensembles; as regras novas ainda não foram testadas
contra o alvo.

### B — Módulo offline no projeto-mapi-ai, só leitura no banco

`mapi_ai.rain.qc_pluviometros` lê `observation_current` com SELECT e grava as flags num arquivo com sha256. A favor:
nada muda no ar; a fase 6, que monta o alvo, roda no mesmo repositório. Contra: as regras existentes passam a ter duas
implementações (Java e Python), com risco de divergir.

### C — Apagar ou corrigir as leituras ruins

Descartada: o bruto é append-only (ADR 0006), e o plano pede que nada seja apagado.

## Decisão

Opção B.

- **Cada leitura** de chuva da PED, da coleta ao vivo e da ANA a até 50 km de Ibura (−8,12; −34,94) ganha uma lista de
  flags e um nível: `OK < INFO < SUSPEITA < FORA_DO_ALVO < ERRO`. O nível é o da flag mais grave.
- **Regras existentes**, com os limiares da API: `PICO_ISOLADO`, `MES_<motivo>` (os 4 motivos do
  `StationMonthChecker`) e `TETO_V55`. A quarentena entra só na contagem do relatório: as linhas dela não chegam a
  `observation_current`.
- **Regras novas**, cada uma com seu ADR:

  | Regra | ADR | Nível |
  |---|---|---|
  | `ACUMULADO_TRAVADO` | 0042 | SUSPEITA |
  | `INTERVALO_LONGO` | 0043 | INFO |
  | `DUPLICADA` | 0044 | INFO |
  | `LIMITE_10MIN`, `LIMITE_60MIN` | 0045 | ERRO |
  | `VIZINHO_INCOERENTE` | 0046 | SUSPEITA |
  | `ENTUPIMENTO` | 0047 | FORA_DO_ALVO |

- **Uso das flags:** elas valem para o alvo e para descrever o dado, e não servem de filtro de entrada num instante t.
  As regras de dia e de mês olham o período inteiro, inclusive depois de t; o filtro ao vivo continua o do ADR 0028.
- **Limiares** das regras novas: escolhidos só com dados até 2025-12-31. 2026 é o ano de teste do rain_v2.
- **Vizinha:** estação canônica diferente da própria (a PED quando informa a hora, senão a coleta ao vivo, como em
  `canonical_rain_hourly_v`). Assim a mesma estação vista por duas fontes não conta como vizinha de si mesma.
- **Hora:** a soma dos blocos com fim na hora, como em `observation_hourly_v`. **Mês:** mês civil em UTC.

## Consequências

Rodada de 2026-12-12, com leituras até 2026-12-12 00:00 UTC (fonte: `data/qc_pluviometros/manifesto.json` no
projeto-mapi-ai, commit `5be9a8c`):

| Nível | Leituras | % |
|---|---:|---:|
| OK | 4.197.173 | 89,4 |
| INFO | 42.250 | 0,9 |
| SUSPEITA | 9.021 | 0,2 |
| FORA_DO_ALVO | 447.363 | 9,5 |
| ERRO | 6 | 0,0 |
| **Total** | **4.695.813** | |

- O relatório por estação está em `docs/estudos/qc-pluviometros/RELATORIO-QC-PLUVIOMETROS.md`.
- O arquivo de flags guarda só as leituras com alguma flag. Leitura que não está nele é OK.
- O risco de divergir da API é coberto em parte: o código em Python segue linha a linha o `StationMonthChecker` e o
  `RainSpatialCheck`, e há um teste sintético por regra (`tests/test_qc_pluviometros.py`, 11 testes). Não comparei
  com a saída da API nos mesmos dados.

## Condições que reabririam a decisão

- O alerta ao vivo precisar das regras novas: aí a opção A volta, com um teste de equivalência entre Java e Python
  nos mesmos dados.
- A fase 6 mostrar que alguma regra tira do alvo eventos confirmados por outra fonte.
