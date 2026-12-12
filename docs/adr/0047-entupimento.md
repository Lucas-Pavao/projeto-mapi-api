# 0047 — Regra de QC: entupimento tira a estação do alvo

- Status: proposto
- Data: 2026-12-12
- Decisores: Claude (autor), Lucas
- Tarefa: Onda 20, fase 4 (QC dos pluviômetros); regra do ADR 0041

## Contexto

Funil entupido mede menos que as vizinhas por semanas. A checagem mensal (ADR 0022) reprova o mês com razão abaixo de
0,5 (`UNDERCATCH`). O plano da onda 20 pede uma regra mais sensível, mas exigindo persistência: menos de 0,6 vez as
vizinhas por 2 meses seguidos tira a estação do alvo.

Até 2025, nos 4.371 estação-meses com pelo menos 2 vizinhas informativas (fonte: `calibracao.json`, `meses`):
- 520 meses têm razão abaixo de 0,6;
- 404 meses têm razão abaixo de 0,5;
- 331 meses ficam em sequências de 2 meses ou mais abaixo de 0,6.

## Opções consideradas

### A — Razão do `StationMonthChecker`

Mediana, entre as vizinhas, da razão estação/vizinha nas horas em comum. Valem as vizinhas a até 10 km com 20 mm ou
mais nessas horas, e são precisas pelo menos 2. A favor: a mesma conta da checagem que já existe; lacuna de uma não
vira falta de chuva da outra.

### B — Total do mês contra a mediana dos totais das vizinhas

Contra: lacuna de uma estação baixa o total sem ser entupimento.

## Decisão

Opção A. Em cada sequência de 2 meses seguidos ou mais com razão abaixo de 0,6, todas as leituras dos meses da
sequência ganham `ENTUPIMENTO` (FORA_DO_ALVO). Um mês sozinho abaixo de 0,6 não marca.

## Consequências

- **Resultado:** 384 estação-meses e 342.821 leituras no histórico inteiro. Dessas, 49.062 não estavam em mês já
  reprovado pela checagem mensal (fonte: `manifesto.json`, detalhe).
- A regra tira do alvo também o mês seguinte a um mês reprovado, se a razão continuar baixa.
- Ela não distingue entupimento de outros defeitos de subcaptação (estação mal instalada, sombra de prédio). Para o
  alvo, o efeito é o mesmo.

## Condições que reabririam a decisão

- A fase 6 mostrar que tirar esses meses deixa o ponto sem alvo em evento importante. Nesse caso, a estação seguinte
  em distância assume, pela regra do ADR 0037.
