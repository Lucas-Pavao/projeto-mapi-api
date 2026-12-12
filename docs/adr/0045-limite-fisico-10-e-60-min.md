# 0045 — Regra de QC: limite físico em 10 min e em 1 h

- Status: proposto
- Data: 2026-12-12
- Decisores: Claude (autor), Lucas
- Tarefa: Onda 20, fase 4 (QC dos pluviômetros); regra do ADR 0041

## Contexto

O teto da V55 (300 mm/h, `variable_catalog.max_value`) pegou o bloco de 242,7 mm em 10 min de Bonsucesso
(09/12/2026). Mas 300 mm/h fica longe do que a rede já mediu de verdade, e valor errado entre o real e o teto passa.

Calibração só com dados até 2025 (fonte: `calibracao.json`, `limites`, no projeto-mapi-ai). Conta como confirmado o
valor em que uma vizinha a até 6 km marcou, na mesma hora, pelo menos 50% da hora da estação:

| | Maior valor confirmado | Estação e hora (UTC) |
|---|---:|---|
| Bloco de até 10 min | 24,9 mm | Alberto Maia (`260345402A`), 06/03/2015 06:30 |
| Hora | 72,9 mm | Jardim Fragoso (`260960004A`), 30/05/2016 08:00 |

Os valores maiores, até 2025, não têm apoio de vizinha (fonte: `calibracao.json`, `maiores_taxas_sem_apoio`):
- ANA São Lourenço da Mata II: 79,0 mm em 15 min (11/01/2021), com a única vizinha a 6 km em 0; e 51,0 mm em 15 min
  (30/01/2022), com as 2 vizinhas em 0;
- 26,85 mm em 10 min, três vezes, em Alto do Céu e Várzea, com 8 a 14 vizinhas em 0. O pico isolado já pega esses e o
  de 2022.

## Opções consideradas

### A — 1,5 vez o maior valor confirmado

Limite com folga sobre o que a rede já mediu de verdade. O fator 1,5 é critério [sem fonte].

### B — Recorde mundial (ordem de 300 mm em 1 h)

Não pega nada que o teto da V55 já não pegue.

### C — Quantil alto (p99,99)

Marca chuva real como erro: o p99,99 da hora é 33,0 mm (fonte: `calibracao.json`, `quantis_hora_mm`), e a rede
tem horas confirmadas de 60 a 73 mm.

## Decisão

Opção A. Limites de 37,4 mm em 10 min e de 109,3 mm em 1 h, nível ERRO.

- `LIMITE_10MIN`: a taxa do bloco (valor × 10 / máx(duração, 10 min)) passa de 37,4 mm. Bloco de 15 min da ANA e
  bloco sem duração da coleta ao vivo entram pela taxa.
- `LIMITE_60MIN`: a soma da hora da série passa de 109,3 mm. Todas as leituras da hora ganham a flag.

## Consequências

- **Resultado:** 6 leituras com nível ERRO no histórico inteiro (fonte: `data/qc_pluviometros/flags.csv.gz`):
  - ANA São Lourenço da Mata II: 79,0 mm em 15 min (11/01/2021) e 68,8 mm em 15 min (21/08/2026);
  - Bonsucesso, coleta ao vivo, 09/12/2026: o bloco de 242,7 mm e mais 3 leituras de 26,8 a 27,1 mm na mesma hora.
- Uma chuva real maior que as já medidas pode ser marcada como erro. Com o fator 1,5, isso exigiria uma hora acima de
  109 mm, 50% acima do recorde confirmado da rede em 12 anos.

## Condições que reabririam a decisão

- Valor acima do limite confirmado por outra fonte (radar, INMET, APAC), ou por 2 vizinhas.
