# 0043 — Regra de QC: intervalo de envio maior que 1 h

- Status: proposto
- Data: 2026-12-12
- Decisores: Claude (autor), Lucas
- Tarefa: Onda 20, fase 4 (QC dos pluviômetros); regra do ADR 0041

## Contexto

A ingestão já põe na quarentena o bloco da PED com mais de 60 min (`GAP / AFTER_GAP`, ADR 0021), porque a chuva dele
pode ter caído em qualquer ponto do intervalo. São 47.616 linhas (fonte: `reports/qc_pluviometros/quarentena.csv` no
projeto-mapi-ai). Sobra um buraco: a leitura seguinte chega depois de mais de 60 min sem dado. A coleta ao vivo e a
ANA não têm a regra da quarentena.

Até 2025, 35.121 leituras vêm depois de mais de 60 min sem dado: 34.651 da PED e 470 da ANA. Comparadas com as
vizinhas (fonte: `calibracao.json`, `depois_da_lacuna`):

| | Depois da lacuna | Todas as leituras |
|---|---:|---:|
| Fração com chuva | 25,0% | 18,9% |
| Razão estação/mediana das vizinhas, na hora (vizinhas ≥ 1 mm) | 0,87 (n = 898) | 1,09 (n = 1.358) |

A leitura de depois da lacuna não vem inflada: não há sinal de acumulado despejado de uma vez. Mas lacuna acontece
mais em hora de chuva, então falta dado justo quando chove.

## Opções consideradas

### A — Marcar como INFO

A leitura está certa. A flag avisa que antes dela falta dado.

### B — Marcar como SUSPEITA

Sem base: os números acima não mostram valor inflado.

## Decisão

Opção A. A primeira leitura depois de mais de 60 min sem nenhuma leitura da mesma série ganha `INTERVALO_LONGO` (INFO).
Na coleta ao vivo, o bloco seco é de 60 min, então só uma espera maior marca.

## Consequências

- **Resultado:** 39.434 leituras (fonte: `manifesto.json`).
- O relatório por estação traz as horas sem dado de cada série. Na fase 6, hora sem dado é lacuna, nunca zero.
- O fato de faltar mais dado em hora de chuva vai como pendência para a fase 6: perda que depende da chuva enviesa o
  alvo para baixo se a lacuna virar zero.

## Condições que reabririam a decisão

- A coleta ao vivo mostrar leitura de depois da lacuna com acumulado (comparar com a PED da mesma estação).
