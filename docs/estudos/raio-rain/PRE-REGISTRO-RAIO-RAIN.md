# Pré-registro — raio da chuva do ponto no treino do `rain_v1` (5, 3 e 2 km e a mais próxima), onda 19

- Data: 2026-12-05 · Status: escrito **antes** de montar os datasets novos e de olhar qualquer métrica deles.
- Pedido do Lucas (05/12): "o rain não faria sentido diminuir o raio do treinamento e não pegar mais 5 km, talvez 3 km ou
  menos; faça essa validação".
- Nada vai ao ar. O `rain_v1` servido e o `rain_v3` em sombra não mudam.

## 1. Por que a régua tem de ser comum

- O `rain_v1` aprende o **maior** acumulado entre as estações a até 5 km. O `rain_v3` aprende a **mais próxima**.
- Cada relatório mede o modelo contra o próprio alvo (`reports/rain_v3/RELATORIO.md`). Isso não diz qual prevê melhor a chuva
  que o alerta usa.
- **Desde 30/11, o alerta e o gatilho da onda 19 usam a estação mais próxima** (ADR 0037). Por isso, a régua comum aqui é o
  alvo `MAIS_PROXIMA`: as colunas `y_*`, `peak_*` e `ev_FORTE_*` do dataset do `rain_v3`, nas mesmas linhas (ponto, instante).

## 2. Variantes

| Variante | Estações "do ponto" | Alvo de treino e entradas `p_*` | Fonte |
|---|---|---|---|
| R5 | a até 5 km | maior entre elas | `rain_v1`, artefatos já gerados |
| R3 | a até 3 km; se não houver nenhuma, a mais próxima a até 5 km | maior entre elas | novo |
| R2 | a até 2 km; com a mesma regra de falta | maior entre elas | novo |
| R0 | a mais próxima válida a até 5 km | a dela | `rain_v3`, artefatos já gerados |

- Estações a até 3 km: Ibura 3, CIn 0, Derby 2, Jaboatão 3, Mascarenhas 2. A até 2 km: 1, 0, 0, 3, 1. Contagem em 05/12 sobre
  `data/rain/ped_stations.csv` e `data/in1165/flood_points.csv`. O CIn cai na regra de falta nas duas variantes, e o Derby na R2.
- Todo o resto é igual ao `rain_v1`: entradas de contexto, split, folga de 6 h, semente 42, XGBoost e passo de treino.

## 3. Comparação (só no teste, a partir de 2025)

- **Modelo comparado:** `gb_rede_om` (o escolhido em 3 h e 6 h nas duas variantes que já existem), com `gb_rede` relatado ao
  lado.
- **Medida principal:** erro de quantil (pinball médio de 50%, 80% e 95%) contra a régua comum, média de 1, 3 e 6 h.
- **Secundárias:**
  - PR-AUC da P(chuva forte em 1 h) contra `ev_FORTE_1h` da régua comum;
  - POD, FAR e CSI no limiar de maior CSI escolhido **na validação contra a mesma régua**;
  - tudo também por ponto.
- **Intervalos:** bootstrap pareado por bloco de dia (1.000, semente 42) da diferença para a R5.

## 4. Regra de decisão (escrita antes)

1. Uma variante "melhora" se o IC95 da diferença de pinball (variante − R5) ficar todo abaixo de 0.
2. Entre as que melhoram, fica a de menor pinball. **Empate (IC contendo 0) fica com a R5**, que é a que está no ar.
3. Se a vencedora melhorar o pinball mas piorar a PR-AUC de chuva forte (IC da diferença todo abaixo de 0), o resultado é
   "troca com custo", e a decisão volta ao Lucas.
4. Nada vai ao ar por este documento. Uma troca do `rain_v1` servido seria ADR e decisão do Lucas.

## 5. Saídas

`projeto-mapi-ai/reports/rain_raio/RELATORIO.md` e `raio.json`. Rodagem:
`MAPI_RAIN_VERSION=rain_r3|rain_r2 python -m mapi_ai.rain.dataset` e `... .train`, depois `python -m mapi_ai.rain.raio`.
