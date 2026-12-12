# 0046 — Regra de QC: vizinho incoerente (hora seca entre vizinhas molhadas)

- Status: proposto
- Data: 2026-12-12
- Decisores: Claude (autor), Lucas
- Tarefa: Onda 20, fase 4 (QC dos pluviômetros); regra do ADR 0041

## Contexto

O pico isolado (ADR 0022) pega a estação molhada entre vizinhas secas. O caso oposto não tem regra: a estação seca
entre vizinhas molhadas. É o que a fase 3 viu em Imbiribeira, com zero em 8 eventos em que Areias, a 2,7 km, marcou de
15 a 159 mm. Na alimentação do alvo pela estação mais próxima (ADR 0037), uma hora assim apaga a chuva do ponto.

Até 2025 (fonte: `calibracao.json` no projeto-mapi-ai):
- 118 estação-horas secas com as vizinhas molhadas, na regra abaixo;
- 221 estação-horas de pico isolado, a regra que já existe.

## Opções consideradas

### A — Espelho do pico isolado

Hora com menos de 1 mm, com pelo menos 2 vizinhas a até 6 km informando a hora, todas com 10 mm ou mais. São os
mesmos números do ADR 0022, ao contrário. A favor: simetria com uma regra já aprovada.

### B — Desvio relativo da mediana das vizinhas

Por exemplo, menos de 20% da mediana. Contra: chuva convectiva varia muito em 6 km, e um limiar relativo sem piso
marca garoa.

## Decisão

Opção A. A leitura ganha `VIZINHO_INCOERENTE` (SUSPEITA, não erro) quando a hora dela tem menos de 1 mm e pelo menos
2 vizinhas a até 6 km informam a mesma hora com 10 mm ou mais cada uma.

## Consequências

- **Resultado:** 216 leituras no histórico inteiro (fonte: `manifesto.json`).
- Lideram Prazeres (31 leituras), Vila da Fábrica (30), Brega e Chique (27) e Engenho Velho (19). Imbiribeira tem 14
  (fonte: `reports/qc_pluviometros/estacoes.csv`).
- A regra é horária e só pega o caso forte. A seca de vários dias fica com o dia em zero (ADR 0042) e com o entupimento
  (ADR 0047).

## Condições que reabririam a decisão

- A fase 6 achar evento perdido no alvo por hora seca que esta regra não pegou.
