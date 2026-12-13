# Relatório — QC dos pluviômetros a até 40 km de Ibura

- Data: 2026-12-12. Onda 20, fase 4. Regras nos ADRs 0041 a 0047.
- Código: `mapi_ai.rain.qc_pluviometros` no projeto-mapi-ai, branch `onda20/qc-pluviometros`, commits `5be9a8c` e `39f653e`.
- Dado: `observation_current` do `mapi_db`, chuva da PED, da coleta ao vivo e da ANA, com fim até 2026-12-12
  00:00 UTC. O sha256 da extração está em `data/qc_pluviometros/manifesto.json`.
- Ponto de referência: Ibura (−8,12; −34,94). São 98 séries a até 40 km: 47 da PED, 49 da coleta ao vivo e 2 da ANA.
  As vizinhas vêm de até 50 km.
- Nada foi apagado e nada mudou no ar: o módulo só lê o banco e grava arquivos.

## 1. Resumo

| Nível | Leituras | % | Regras |
|---|---:|---:|---|
| OK | 4.197.173 | 89,4 | nenhuma |
| INFO | 42.250 | 0,9 | `INTERVALO_LONGO`, `DUPLICADA` |
| SUSPEITA | 9.021 | 0,2 | `ACUMULADO_TRAVADO`, `VIZINHO_INCOERENTE`, `PICO_ISOLADO` |
| FORA_DO_ALVO | 447.363 | 9,5 | `ENTUPIMENTO`, `MES_*` (checagem mensal) |
| ERRO | 6 | 0,0 | `LIMITE_10MIN`, `LIMITE_60MIN`, `TETO_V55` |

(fonte: `manifesto.json`. Os totais incluem as séries entre 40 e 50 km, que só servem de vizinha.)

| Regra | Leituras | Nova? |
|---|---:|---|
| `ENTUPIMENTO` | 342.821 (49.062 fora de mês já reprovado) | sim, ADR 0047 |
| `MES_UNDERCATCH` | 241.651 | não |
| `MES_STUCK_ZERO` | 138.069 | não |
| `INTERVALO_LONGO` | 39.434 | sim, ADR 0043 |
| `ACUMULADO_TRAVADO` | 31.284 (4.394 por valor repetido, 26.890 por dia em zero) | sim, ADR 0042 |
| `MES_OVERCATCH` | 11.113 | não |
| `DUPLICADA` | 9.822 | sim, ADR 0044 |
| `MES_PARTIAL_COVERAGE` | 9.769 | não |
| `PICO_ISOLADO` | 898 | não |
| `VIZINHO_INCOERENTE` | 216 | sim, ADR 0046 |
| `TETO_V55` | 5 | não |
| `LIMITE_60MIN` | 4 | sim, ADR 0045 |
| `LIMITE_10MIN` | 3 | sim, ADR 0045 |

Uma leitura pode ter mais de uma flag. A quarentena da ingestão não entra nessas contas: as linhas dela não chegam a
`observation_current` e aparecem só na última coluna da tabela A.

## 2. Achado principal: o alvo de Ibura tem pouca estação boa nas janelas do rain_v2

Nas 8 PED mais próximas, a fração das horas de cada janela com leitura, e a fração com leitura e só leituras OK:

| Código | Nome | km | treino: horas com leitura %, horas só com leitura OK % | calibração: horas com leitura %, horas só com leitura OK % | teste: horas com leitura %, horas só com leitura OK % |
|---|---|---:|---|---|---|
| `261160606G` | Lagoa Encantada - COHAB | 1,1 | 96,4, 86,8 | 98,8, 65,4 | 22,9, 22,1 |
| `261160611G` | UR12 - COHAB II | 1,6 | 25,6, 18,3 | 0,0, 0,0 | 0,0, 0,0 |
| `261160615A` | Ibura | 1,7 | 0,5, 0,0 | 37,5, 34,8 | 7,9, 3,2 |
| `261160621A` | Areias | 2,3 | 41,9, 37,9 | 0,0, 0,0 | 68,3, 67,6 |
| `261160609A` | Imbiribeira | 2,9 | 82,1, 65,1 | 98,0, 64,1 | 79,4, 9,3 |
| `260790103A` | Cavaleiro | 4,3 | 2,6, 1,3 | 0,0, 0,0 | 43,3, 43,1 |
| `260790104G` | Alto do Reservatório | 4,5 | 60,6, 52,9 | 4,1, 1,7 | 2,9, 0,2 |
| `260790102A` | Cavaleiro 2 | 4,7 | 16,8, 9,0 | 0,0, 0,0 | 0,0, 0,0 |

(fonte: `flags.csv.gz` e `entrada_leituras.csv.gz` no projeto-mapi-ai; janelas do plano da onda 20, fase 7.)

- **Treino (14/03/2024 a 30/09/2025):** só Lagoa Encantada, a 1,1 km, tem mais de 85% das horas boas. Ibura, a
  estação com o nome do ponto, tem 0,5% das horas com leitura.
- **Calibração (out a dez/2025):** Lagoa Encantada e Imbiribeira têm cerca de 65% das horas boas. Areias não tem
  nenhuma leitura.
- **Teste (2026):** Lagoa Encantada para em 20/03/2026. Imbiribeira tem leitura em 79% das horas, mas 89% das
  leituras ficam fora do alvo (mês reprovado ou entupimento). Sobra Areias, com 68% das horas boas.
- **Consequência para a fase 6:** com a regra da estação mais próxima (ADR 0037), a estação que dá o alvo muda de uma
  janela para outra, e o teste fica quase todo com Areias. A fase 6 precisa relatar, por janela, qual estação deu o
  alvo e quanto do alvo é lacuna.

## 3. Por estação

As colunas Travado, Incoerente e Pico isolado contam leituras. Meses: reprovados na checagem mensal, em entupimento e
o total com leitura. Horas sem dado: soma das lacunas de mais de 60 min.

### Tabela A — PED e ANA

| Fonte | Código | Nome | km | Período | Leituras | OK % | INFO % | SUSPEITA % | FORA_DO_ALVO % | ERRO | Travado | Incoerente | Pico isolado | Meses: reprovados / entupidos / total | Horas sem dado | Quarentena |
|---|---|---|---:|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---|---:|---:|
| PED | `261160606G` | Lagoa Encantada - COHAB | 1,1 | 2019-05 a 2026-03 | 55.370 | 92,1 | 2,0 | 0,2 | 5,7 | 0 | 192 | 0 | 7 | 5 / 2 / 74 | 13.676 | 1.223 |
| PED | `261160611G` | UR12 - COHAB II | 1,6 | 2021-03 a 2024-08 | 26.740 | 94,5 | 1,5 | 0,0 | 4,0 | 0 | 0 | 0 | 0 | 1 / 2 / 32 | 8.702 | 430 |
| PED | `261160615A` | Ibura | 1,7 | 2014-08 a 2026-12 | 100.043 | 95,7 | 0,6 | 0,1 | 3,6 | 0 | 49 | 0 | 49 | 17 / 0 / 123 | 34.158 | 1.110 |
| PED | `261160621A` | Areias | 2,3 | 2014-10 a 2026-12 | 116.998 | 95,6 | 0,4 | 0,1 | 3,9 | 0 | 191 | 0 | 0 | 6 / 2 / 132 | 14.409 | 576 |
| PED | `261160609A` | Imbiribeira | 2,9 | 2013-12 a 2026-11 | 128.848 | 73,5 | 0,8 | 0,1 | 25,7 | 0 | 937 | 14 | 19 | 38 / 32 / 147 | 16.303 | 1.331 |
| PED | `260790103A` | Cavaleiro | 4,3 | 2013-09 a 2026-12 | 106.907 | 90,1 | 1,4 | 0,1 | 8,3 | 0 | 1.020 | 17 | 15 | 13 / 12 / 128 | 42.043 | 2.051 |
| PED | `260790104G` | Alto do Reservatório | 4,5 | 2019-05 a 2026-10 | 27.887 | 80,8 | 2,1 | 0,4 | 16,7 | 0 | 267 | 0 | 2 | 21 / 4 / 55 | 43.785 | 1.792 |
| PED | `260790102A` | Cavaleiro 2 | 4,7 | 2014-03 a 2024-07 | 110.961 | 86,1 | 0,3 | 0,1 | 13,4 | 0 | 1.475 | 3 | 6 | 19 / 16 / 122 | 11.536 | 573 |
| PED | `260790106A` | Piedade | 4,7 | 2014-08 a 2026-07 | 110.964 | 89,1 | 0,5 | 0,1 | 10,3 | 0 | 97 | 0 | 20 | 11 / 10 / 131 | 15.271 | 588 |
| PED | `260790101A` | Muribeca | 5,1 | 2014-03 a 2026-12 | 110.733 | 97,7 | 0,6 | 0,1 | 1,6 | 0 | 75 | 0 | 42 | 4 / 4 / 133 | 29.485 | 1.032 |
| PED | `260790102G` | Alto Vento | 5,2 | 2019-05 a 2024-09 | 54.304 | 86,8 | 2,0 | 0,1 | 11,1 | 0 | 432 | 0 | 3 | 7 / 7 / 65 | 2.448 | 1.193 |
| PED | `261160619A` | San Martin | 5,5 | 2014-08 a 2026-12 | 88.226 | 93,3 | 0,4 | 0,1 | 6,2 | 0 | 73 | 0 | 13 | 6 / 4 / 105 | 39.244 | 472 |
| PED | `261160617A` | Pina | 6,3 | 2014-08 a 2026-12 | 130.097 | 82,8 | 0,4 | 0,1 | 16,7 | 0 | 870 | 0 | 28 | 28 / 23 / 149 | 3.831 | 739 |
| PED | `260790115H` | Santana | 6,7 | 2023-05 a 2026-12 | 40.414 | 97,6 | 0,0 | 0,3 | 2,1 | 0 | 290 | 5 | 18 | 1 / 0 / 44 | 164 | 6 |
| PED | `260790104A` | Prazeres | 7,7 | 2014-03 a 2026-12 | 121.593 | 81,0 | 0,5 | 1,0 | 17,5 | 0 | 1.534 | 31 | 24 | 24 / 21 / 142 | 22.544 | 1.499 |
| PED | `260790108A` | Curado 4 | 8,1 | 2014-08 a 2026-07 | 105.151 | 99,5 | 0,5 | 0,0 | 0,0 | 0 | 24 | 0 | 18 | 0 / 0 / 115 | 26.911 | 622 |
| PED | `260790119H` | Engenho Velho | 8,2 | 2023-05 a 2026-12 | 36.557 | 62,4 | 0,0 | 0,1 | 37,5 | 0 | 1.464 | 19 | 3 | 18 / 17 / 44 | 550 | 9 |
| PED | `260790107A` | Centro | 8,3 | 2014-08 a 2026-06 | 98.996 | 93,6 | 0,4 | 0,1 | 5,9 | 0 | 217 | 3 | 53 | 11 / 5 / 110 | 32.048 | 725 |
| PED | `261160603G` | Brega e Chique | 10,1 | 2019-05 a 2026-06 | 67.367 | 75,2 | 1,9 | 0,1 | 22,8 | 0 | 2.494 | 27 | 5 | 21 / 20 / 86 | 5.446 | 1.485 |
| PED | `261160601A` | Varzea | 10,3 | 2013-10 a 2026-12 | 109.559 | 89,8 | 0,8 | 0,2 | 9,2 | 0 | 489 | 2 | 45 | 18 / 8 / 132 | 37.430 | 2.435 |
| PED | `261160620A` | Porto | 10,4 | 2014-10 a 2026-12 | 138.794 | 94,0 | 1,0 | 0,1 | 4,9 | 0 | 147 | 0 | 18 | 14 / 6 / 146 | 14.889 | 2.084 |
| PED | `261160610A` | Alto Mandu | 10,8 | 2014-03 a 2026-12 | 115.775 | 96,9 | 0,7 | 0,3 | 2,1 | 0 | 359 | 0 | 11 | 4 / 0 / 129 | 26.333 | 1.020 |
| PED | `261160623A` | RECIFE - APAC | 11,0 | 2017-10 a 2026-12 | 37.126 | 91,1 | 1,4 | 0,1 | 7,3 | 0 | 51 | 0 | 0 | 4 / 2 / 49 | 49.274 | 823 |
| PED | `261160604G` | Barreira | 11,0 | 2019-06 a 2026-12 | 47.209 | 95,6 | 2,4 | 0,0 | 2,0 | 0 | 0 | 0 | 6 | 2 / 0 / 63 | 27.232 | 1.228 |
| PED | `261160618A` | Torreão | 11,1 | 2014-08 a 2026-12 | 121.254 | 90,5 | 0,5 | 0,1 | 8,9 | 0 | 775 | 1 | 0 | 13 / 8 / 144 | 9.959 | 750 |
| PED | `260345403A` | Bairro dos Estados | 11,1 | 2014-08 a 2026-12 | 75.205 | 88,8 | 0,7 | 0,0 | 10,4 | 0 | 672 | 0 | 18 | 9 / 8 / 95 | 52.074 | 786 |
| PED | `261160603A` | Dois Irmãos | 11,3 | 2013-12 a 2026-12 | 129.319 | 94,2 | 0,6 | 0,2 | 5,0 | 0 | 408 | 0 | 0 | 9 / 7 / 138 | 23.992 | 996 |
| PED | `261160613A` | Morro da Conceição | 11,6 | 2014-08 a 2026-12 | 88.157 | 94,3 | 0,3 | 0,1 | 5,3 | 0 | 72 | 0 | 0 | 10 / 4 / 116 | 37.676 | 1.061 |
| PED | `260345401G` | Convento Carmelo | 11,8 | 2021-05 a 2026-12 | 57.657 | 77,0 | 1,0 | 0,5 | 21,6 | 0 | 1.338 | 4 | 29 | 16 / 16 / 68 | 1.169 | 809 |
| PED | `260345401A` | Timbi | 12,0 | 2013-09 a 2026-12 | 136.519 | 82,9 | 1,0 | 0,3 | 15,7 | 0 | 753 | 6 | 33 | 17 / 21 / 140 | 20.302 | 1.780 |
| PED | `260345404A` | Jardim Primavera | 12,1 | 2014-08 a 2026-12 | 142.561 | 98,9 | 0,4 | 0,1 | 0,6 | 0 | 102 | 0 | 6 | 1 / 0 / 149 | 3.670 | 689 |
| PED | `261160608A` | Corrego Jenipapo | 12,6 | 2014-02 a 2026-06 | 98.268 | 96,8 | 0,5 | 1,1 | 1,6 | 0 | 1.059 | 0 | 6 | 3 / 0 / 109 | 40.672 | 1.228 |
| PED | `261160616G` | COMPAZ - Alto Sta. Terezinha | 13,0 | 2023-11 a 2026-12 | 32.192 | 94,2 | 0,9 | 0,2 | 4,6 | 0 | 74 | 0 | 4 | 2 / 0 / 38 | 396 | 311 |
| PED | `260345402A` | Alberto Maia | 13,1 | 2014-08 a 2026-12 | 81.935 | 97,3 | 0,5 | 0,1 | 2,1 | 0 | 126 | 0 | 2 | 6 / 4 / 101 | 48.077 | 988 |
| PED | `261160607A` | Alto do Céu | 13,1 | 2014-03 a 2026-06 | 85.207 | 96,8 | 0,9 | 0,0 | 2,3 | 0 | 24 | 0 | 74 | 10 / 0 / 115 | 45.652 | 1.240 |
| PED | `261160615G` | COMPESA - Alto da Brasileira | 13,2 | 2023-11 a 2024-09 | 9.361 | 98,9 | 1,1 | 0,0 | 0,0 | 0 | 0 | 0 | 2 | 0 / 0 / 11 | 137 | 99 |
| PED | `261160605A` | Nova Descoberta | 13,3 | 2013-12 a 2026-12 | 122.760 | 81,2 | 0,9 | 0,3 | 17,5 | 0 | 1.251 | 2 | 74 | 25 / 22 / 146 | 18.335 | 1.736 |
| PED | `261160614A` | Campina do Barreto | 13,6 | 2014-08 a 2026-12 | 117.665 | 93,7 | 0,7 | 0,1 | 5,5 | 0 | 104 | 0 | 5 | 5 / 7 / 146 | 14.694 | 1.165 |
| PED | `261160612A` | Guabiraba | 14,0 | 2014-08 a 2026-12 | 69.259 | 96,7 | 0,6 | 0,1 | 2,6 | 0 | 34 | 0 | 8 | 4 / 2 / 74 | 58.808 | 456 |
| PED | `261160613G` | COMPESA - Alto da Esperança | 14,1 | 2023-11 a 2025-06 | 16.575 | 85,4 | 0,8 | 0,1 | 13,6 | 0 | 200 | 4 | 1 | 3 / 2 / 20 | 221 | 155 |
| PED | `260345405A` | Vila da Fábrica | 14,2 | 2014-08 a 2026-12 | 132.445 | 64,8 | 0,9 | 0,1 | 34,2 | 0 | 4.579 | 30 | 5 | 23 / 25 / 139 | 23.458 | 1.452 |
| PED | `261160606A` | Dois Unidos | 14,2 | 2013-12 a 2026-12 | 120.825 | 84,2 | 0,8 | 0,2 | 14,8 | 0 | 1.096 | 2 | 6 | 26 / 26 / 141 | 22.561 | 1.350 |
| PED | `260960001G` | Caixa D'Água | 14,4 | 2019-05 a 2025-06 | 53.961 | 95,2 | 2,3 | 0,1 | 2,5 | 0 | 25 | 0 | 3 | 8 / 0 / 74 | 9.119 | 1.650 |
| PED | `260960002A` | Aguazinha | 14,7 | 2014-08 a 2026-07 | 95.684 | 90,7 | 0,6 | 0,1 | 8,6 | 0 | 1.055 | 3 | 32 | 19 / 10 / 119 | 30.452 | 1.021 |
| PED | `260960001A` | Águas Compridas | 15,5 | 2013-09 a 2026-12 | 119.621 | 91,0 | 1,1 | 0,8 | 7,1 | 0 | 1.168 | 18 | 37 | 8 / 5 / 121 | 39.111 | 1.621 |
| PED | `260960004A` | Jardim Fragoso | 16,1 | 2014-08 a 2026-12 | 128.077 | 85,9 | 0,4 | 0,1 | 13,6 | 0 | 837 | 6 | 14 | 22 / 6 / 147 | 11.832 | 845 |
| ANA | `39187800` | SÃO LOURENÇO DA MATA II | 17,4 | 2021-01 a 2026-11 | 178.298 | 78,0 | 0,1 | 0,3 | 21,5 | 0 | 2.734 | 13 | 57 | 15 / 12 / 71 | 6.150 | 0 |
| PED | `260960005A` | Tabajara | 18,2 | 2014-08 a 2026-07 | 110.693 | 94,4 | 0,3 | 0,1 | 5,2 | 0 | 51 | 6 | 30 | 5 / 2 / 124 | 19.676 | 440 |
| ANA | `39370100` | ENGENHO MARANHÃO | 35,6 | 2021-06 a 2026-11 | 168.984 | 99,9 | 0,1 | 0,0 | 0,0 | 0 | 0 | 0 | 0 | 1 / 0 / 66 | 4.474 | 0 |

### Tabela B — coleta ao vivo (desde 08/11/2026)

| Código | Nome | km | Leituras | OK % | INFO % (duplicada da PED) | SUSPEITA % | FORA_DO_ALVO % | ERRO | Horas sem dado |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|
| `261160615A` | [CEMADEN] Ibura | 1,7 | 33 | 87,9 | 12,1 | 0,0 | 0,0 | 0 | 94 |
| `261160621A` | [CEMADEN] Areias | 2,3 | 472 | 0,0 | 71,2 | 0,0 | 28,8 | 0 | 380 |
| `261160609A` | [CEMADEN] Imbiribeira | 2,9 | 16 | 6,2 | 93,8 | 0,0 | 0,0 | 0 | 356 |
| `260790103A` | [CEMADEN] Cavaleiro | 4,3 | 468 | 0,0 | 100,0 | 0,0 | 0,0 | 0 | 381 |
| `260790101A` | [APAC] Muribeca | 5,1 | 221 | 98,2 | 1,8 | 0,0 | 0,0 | 0 | 162 |
| `261160619A` | [CEMADEN] San Martin | 5,5 | 474 | 0,0 | 100,0 | 0,0 | 0,0 | 0 | 379 |
| `261160617A` | [CEMADEN] Pina | 6,3 | 465 | 0,0 | 72,3 | 0,0 | 27,7 | 0 | 380 |
| `260790104A` | [CEMADEN] Prazeres | 7,7 | 480 | 0,0 | 100,0 | 0,0 | 0,0 | 0 | 382 |
| `261160603G` | [CEMADEN] Brega E Chique [G] | 10,1 | 2.582 | 99,5 | 0,5 | 0,0 | 0,0 | 0 | 376 |
| `261160601A` | [CEMADEN 01] Várzea | 10,3 | 472 | 0,0 | 100,0 | 0,0 | 0,0 | 0 | 390 |
| `261160620A` | [CEMADEN] Porto | 10,4 | 471 | 0,0 | 100,0 | 0,0 | 0,0 | 0 | 382 |
| `261160610A` | [CEMADEN] Alto Mandu | 10,8 | 488 | 0,0 | 100,0 | 0,0 | 0,0 | 0 | 380 |
| `261160623A` | [APAC] Sede | 11,0 | 447 | 87,7 | 12,3 | 0,0 | 0,0 | 0 | 465 |
| `261160618A` | [CEMADEN] Torreão | 11,1 | 92 | 0,0 | 100,0 | 0,0 | 0,0 | 0 | 738 |
| `260345403A` | [CEMADEN] Bairro dos Estados | 11,1 | 129 | 0,8 | 99,2 | 0,0 | 0,0 | 0 | 714 |
| `261160603A` | [CEMADEN] Dois Irmãos | 11,3 | 484 | 0,0 | 100,0 | 0,0 | 0,0 | 0 | 380 |
| `261160613A` | [CEMADEN] Morro da conceição | 11,6 | 476 | 0,0 | 100,0 | 0,0 | 0,0 | 0 | 379 |
| `260345401A` | [CEMADEN] Timbi | 12,0 | 474 | 0,0 | 100,0 | 0,0 | 0,0 | 0 | 383 |
| `260345404A` | [APAC] Jardim Primavera | 12,1 | 486 | 0,0 | 100,0 | 0,0 | 0,0 | 0 | 379 |
| `261160616G` | [CEMADEN] Compaz - Alto Sta. Terezinha [G] | 13,0 | 1.019 | 0,5 | 99,5 | 0,0 | 0,0 | 0 | 382 |
| `260345402A` | [CEMADEN] Alberto Maia | 13,1 | 167 | 0,0 | 100,0 | 0,0 | 0,0 | 0 | 665 |
| `260290205A` | [CEMADEN] Pontes dos Carvalhos | 13,3 | 47 | 85,1 | 14,9 | 0,0 | 0,0 | 0 | 734 |
| `261160605A` | [APAC] Nova Descoberta | 13,3 | 480 | 0,0 | 100,0 | 0,0 | 0,0 | 0 | 378 |
| `261160614A` | [CEMADEN] Campina do Barreto | 13,6 | 267 | 0,4 | 99,6 | 0,0 | 0,0 | 0 | 555 |
| `261160612A` | [APAC] Guabiraba | 14,0 | 464 | 0,0 | 100,0 | 0,0 | 0,0 | 0 | 382 |
| `260345405A` | [CEMADEN] Vila da Fábrica | 14,2 | 225 | 0,4 | 99,6 | 0,0 | 0,0 | 0 | 606 |
| `261160606A` | [CEMADEN] Dois Unidos | 14,2 | 427 | 0,2 | 74,2 | 0,0 | 25,5 | 0 | 408 |
| `261370104A` | [CEMADEN] Rua dos Milagres | 14,8 | 305 | 91,2 | 8,8 | 0,0 | 0,0 | 0 | 485 |
| `260960001A` | [CEMADEN] Águas Compridas | 15,5 | 500 | 0,0 | 67,2 | 0,0 | 32,8 | 0 | 381 |
| `260960003A` | [CEMADEN] Bonsucesso | 15,8 | 188 | 70,2 | 4,8 | 22,9 | 0,0 | 4 | 681 |
| `260960004A` | [APAC] Ouro Preto | 16,1 | 467 | 0,0 | 72,0 | 0,0 | 28,1 | 0 | 380 |
| `261370101A` | [APAC] Chã da Tábua | 17,4 | 40 | 70,0 | 30,0 | 0,0 | 0,0 | 0 | 776 |
| `260940202A` | [APAC] ETA Compesa | 17,7 | 472 | 97,9 | 2,1 | 0,0 | 0,0 | 0 | 379 |
| `260345406A` | [CEMADEN] Aldeia | 19,8 | 481 | 97,9 | 2,1 | 0,0 | 0,0 | 0 | 379 |
| `260290203A` | [APAC] Torrinha | 21,2 | 219 | 97,7 | 2,3 | 0,0 | 0,0 | 0 | 161 |
| `261070705A` | [APAC] Janga 2 | 23,5 | 468 | 97,9 | 2,1 | 0,0 | 0,0 | 0 | 380 |
| `260290202A` | [APAC] Charneca | 23,5 | 33 | 60,6 | 39,4 | 0,0 | 0,0 | 0 | 344 |
| `260005402A` | [APAC] Trindade Santa | 24,9 | 51 | 88,2 | 11,8 | 0,0 | 0,0 | 0 | 23 |
| `261070704A` | [CEMADEN] Janga | 25,6 | 245 | 90,6 | 9,4 | 0,0 | 0,0 | 0 | 613 |
| `260680404A` | [CEMADEN] Cruz de Rebouças | 27,5 | 461 | 97,6 | 2,4 | 0,0 | 0,0 | 0 | 380 |
| `260940201A` | [APAC] Bonança | 28,1 | 472 | 97,9 | 2,1 | 0,0 | 0,0 | 0 | 380 |
| `261060804A` | [CEMADEN] G2 - Rua Castelo Branco | 28,3 | 452 | 94,5 | 5,5 | 0,0 | 0,0 | 0 | 410 |
| `260680405A` | [CEMADEN] Cruz de Rebouças 2 | 29,0 | 26 | 92,3 | 7,7 | 0,0 | 0,0 | 0 | 394 |
| `260720801G` | [CEMADEN] Vara da Justiça [G] | 33,7 | 1.000 | 98,6 | 1,4 | 0,0 | 0,0 | 0 | 383 |
| `260720801A` | [APAC] IFPE | 34,0 | 450 | 97,1 | 2,9 | 0,0 | 0,0 | 0 | 383 |
| `260680403A` | [APAC] Alto do Céu | 34,8 | 103 | 87,4 | 12,6 | 0,0 | 0,0 | 0 | 692 |
| `260720805A` | [APAC] Núcleo Maranhão | 35,0 | 51 | 52,9 | 47,1 | 0,0 | 0,0 | 0 | 763 |
| `260720804A` | [CEMADEN] Rurópolis | 35,4 | 34 | 52,9 | 47,1 | 0,0 | 0,0 | 0 | 763 |
| `260760401A` | [APAC] SERES | 39,9 | 56 | 94,6 | 5,4 | 0,0 | 0,0 | 0 | 21 |

(fonte: `reports/qc_pluviometros/estacoes.csv` no projeto-mapi-ai.)

## 4. Outros achados

- **Coleta ao vivo:** em 5 séries, dezembro de 2026 fica reprovado por subcaptação, com razão entre 0,36 e 0,46 contra
  as vizinhas: Areias, Pina, Águas Compridas, Ouro Preto (Jardim Fragoso). Dois Unidos fica em zero (fonte:
  `checagem_mensal.csv`). O mês tem só 11 dias e de 2 a 5 vizinhas. É coerente com a fase 3: o feed ao vivo perde
  leituras, e perda dentro de hora de chuva baixa o total da hora. Interessa ao rain_v2 no modo sombra, que usa a
  coleta ao vivo como entrada.
- **ANA São Lourenço da Mata II:** 21,5% das leituras ficam fora do alvo, e ela tem os 2 maiores valores marcados como
  ERRO do histórico (79,0 e 68,8 mm em 15 min, ambos sem apoio de vizinha).
- **Vila da Fábrica, Engenho Velho e Brega e Chique:** de 23% a 38% das leituras fora do alvo e as maiores contagens de
  acumulado travado.
- **Bonsucesso (coleta ao vivo):** as 6 leituras ERRO de 09/12/2026 são o caso que motivou a V55. A V55 descartou o
  bloco de 242,7 mm; o limite novo marca também as outras 3 leituras daquela hora.

## 5. O que este relatório não faz

- Não testa se as flags melhoram o alvo. Isso é da fase 6, com o alvo montado com e sem elas.
- Não compara com a saída da checagem mensal da API nos mesmos dados (ADR 0041).
- APAC e INMET ficam de fora: não há série de 10 min deles no banco.

## 6. Como refazer

```bash
cd projeto-mapi-ai
python -m mapi_ai.rain.qc_pluviometros --ate 2026-12-12T00:00:00Z
PYTHONPATH=. python scripts/qc_pluviometros_calibracao.py
python -m pytest tests/test_qc_pluviometros.py
```

O resultado muda se chegar PED atrasada com fim antes de `--ate`. O sha256 da extração, no manifesto, diz qual dado
foi usado.
