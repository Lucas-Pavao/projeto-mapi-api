# Pré-registro — "Ibura v0": índice chuva × maré com a maré prevista à frente (onda 18)

- Data: 2026-12-05 · Status: escrito **antes** de montar o dataset novo e de rodar qualquer métrica.
- Origem: relatório de pesquisa colado pelo Lucas em 05/12 ("MAPi – Ibura (Av. Recife): o que falta para ter uma previsão
  mínima e explicável"), item 3 do plano até 08/12. Decisão do Lucas: "vamos fazer o que é dito aqui".
- Complementa o `PRE-REGISTRO-INDICE-CAIXA-BRANCA.md` (ADR 0031). Mesma unidade, período e rótulo; muda a série de chuva, a
  forma da maré e entra a chuva antecedente.

## 1. Declaração de contaminação

- Os 18 dias da Defesa Civil já foram olhados (regra 1 da onda 16). Isto é **ajuste e diagnóstico dentro da amostra de
  calibração, não validação**. A validação é a de 2027, com rótulos lacrados.
- Antes de escrever este texto, olhei a tabela dos 37 positivos do dataset do ADR 0031 (`mapi_ai.indice.dataset()`): todos têm
  chuva de 6 h ≥ 35 mm, e não há nenhum dia de alagamento sem chuva no rótulo. Isso motivou a seção 5 (ramo maré/bombas só
  descritivo). Nenhuma métrica dos modelos novos foi calculada.

## 2. Unidade, período e rótulo

- Ponto-dia local (America/Recife), nos 5 pontos, de 01/09/2021 a 25/06/2024.
- Dia entra só com 144 passos de 10 min com valor, e com as 72 h anteriores ao fim da janela de 6 h com valor.
- Positivo: registro da Defesa Civil (CKAN, só "alagamento") a até 2 km do ponto no dia. Negativo: todo outro ponto-dia
  calculável. "Sem registro" não é "sem alagamento"; o recall é sobre o que foi comunicado.
- Os 5 pontos entram juntos (37 positivos esperados, 11 em Ibura). Ibura sozinho tem poucos positivos para ajustar 3
  coeficientes; o resultado é reportado também só em Ibura.

## 3. Série e entradas

- Série de chuva: **`MAIS_PROXIMA`** (ADR 0037, a do ar), `data/chuva_ponto/MAIS_PROXIMA/`, exportada em 30/11 (Fase 15).
  O ADR 0031 usou a série do máximo; a regra de 25 mm é recalculada na série nova para comparar no mesmo dado.
- t* = fim da janela de 6 h móveis de maior chuva no dia.

| Entrada | Unidade | Definição | Fonte | Nulo | Justificativa |
|---|---|---|---|---|---|
| `chuva_6h_mm` | mm | maior chuva em 6 h móveis no dia | série do ponto | dia sai | volume que enche o bolsão |
| `mare_max_prox_6h_m` | m (NR do porto) | maior maré prevista em (t*, t* + 6 h] | tábua DHN, cosseno a cada 10 min (`fatores_5anos.tide_10min`) | dia sai | a saída por gravidade para o Tejipió fica travada na preamar; é previsão publicada antes (exceção declarada da regra de vazamento) |
| `chuva_72h_mm` | mm | chuva em 72 h terminando em t* | série do ponto | dia sai | solo e canais já carregados |

## 4. Modelos

1. Regra "chuva de 6 h ≥ 25 mm" (linha de base), na série nova.
2. **v0-A**: logística L2, C = 1,0, as 3 entradas padronizadas no treino de cada dobra, **sem** peso de classe (o ADR 0031
   mostrou que o peso balanceado estraga a probabilidade).
3. **v0-B**: v0-A mais a interação `chuva_6h_mm × mare_max_prox_6h_m` (4 coeficientes).
4. Referência: a logística do ADR 0031 refeita na série nova (chuva 6 h, máximo de 30 min, maré na hora), com os mesmos
   parâmetros da v0-A, para separar o efeito da série do efeito das entradas novas.

Sem busca de hiperparâmetro. Semente 42.

## 5. Ramo maré/bombas (só descritivo)

- O rótulo não tem dia de alagamento sem chuva, então não há como calibrar um limiar de maré.
- Conta-se, em Ibura, quantos dias por ano teriam preamar prevista ≥ 1,86 m (o único caso com altura citada, 24/04/2026,
  fonte de notícia, não conferida) com chuva de 6 h < 5 mm. É a exposição de um alerta "só maré" com esse limiar, sem dizer
  se acerta.

## 6. Validação e métricas

- `GroupKFold` por dia, 5 dobras. Fora da dobra: AUC, PR-AUC, Brier e Brier skill score contra a climatologia do treino de
  cada dobra, com IC95 por bootstrap de dia (1.000, semente 42).
- Ponto de operação: o limiar que marca o mesmo número de ponto-dias que a regra; aí, POD e falsos por ponto-ano (no total e
  em Ibura).
- Confiabilidade em 10 faixas.
- Interpretação (ajuste no conjunto todo): razão de chances por 10 mm (chuvas) e por 0,5 m (maré), IC por bootstrap de dia;
  curva P(registro) contra `chuva_6h_mm` para maré 1,0, 1,5 e 2,0 m, com `chuva_72h_mm` na mediana dos ponto-dias.

## 7. Regra de leitura (escrita antes)

- A maré "tem efeito" só se o IC95 da razão de chances por 0,5 m na v0-A ficar todo acima de 1.
- A v0 "melhora a regra" só se o IC95 da diferença de PR-AUC (v0-A − regra), por bootstrap pareado de dia, ficar todo acima
  de 0. Caso contrário, o relatório diz que não melhora.
- Nada daqui vai para a tela como nível. O que pode ir para a apresentação de 08/12 é a curva da seção 6 com o aviso
  "ajuste dentro da amostra".

## 8. Saídas

`projeto-mapi-ai/reports/ibura_v0/RELATORIO.md`, `ibura_v0.json`, `curva_chuva_mare.png`, `confiabilidade.png`. Comando:
`python -m mapi_ai.ibura_v0`.
