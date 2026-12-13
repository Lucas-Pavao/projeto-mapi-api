# Pré-registro — rain_v2: chuva de 0 a 4 h por janela, Ibura

- Status: **aprovado pelo Lucas em 2026-12-13**, com as três propostas da seção 7 adotadas. Fixado neste commit, antes de
  qualquer treino.
- Data: 2026-12-13
- Base: plano do rain_v2 de 12/12/2026 (fase 7); ADR 0049 (rótulos e bases); decisão do Lucas de 13/12 (calibração em
  blocos dentro do treino).
- Código: `projeto-mapi-ai/mapi_ai/rain_v2/`. As bases e as métricas são as da fase 6.

## 1. Dados

- **Treino:** emissões de 14/03/2024 a 30/09/2025.
- **Calibração:** fora da amostra, em blocos dentro do treino (decisão de 13/12). O treino é cortado em 4 blocos
  contíguos no tempo, com folga de 4 h entre eles. Cada bloco é previsto por um modelo ajustado nos outros três. A
  regressão isotônica de cada limiar é ajustada nessas previsões fora do bloco. O modelo final é ajustado no treino
  inteiro.
- **Conferência:** 01/10 a 31/12/2025. Só é relatada e não escolhe nada. Ela não tem evento de 10 mm/h nem de chuva
  forte (fase 6).
- **Teste:** 01/01 a 30/11/2026, aberto uma vez, com o ok do Lucas (fase 8).
  - 2026 já foi visto na avaliação do rain_v1 e do rain_v3.
  - A validação final de verdade é a quadra chuvosa de 2027, em modo sombra.
- **Unidade:** emissão t a cada 10 min × janela k (0–1, 1–2, 2–3 e 3–4 h). O treino usa uma emissão a cada 30 min (como
  o rain_v1), e a avaliação usa todas.
- **Alvo:** ADR 0049. A estação mais próxima, só com leituras OK ou INFO no QC da fase 4.

## 2. Entradas (todas como estavam em t)

| Grupo | Entradas | Fonte |
|---|---|---|
| Chuva no ponto | `p_10`, `p_30`, `p_60`, `p_180`, `p_trend` (MAIS_PROXIMA, sem QC) | `mapi_ai/rain/features.py` |
| Olheiros | estações entre Ibura e o mar, a leste e na costa: chuva de 10 a 60 min, tendência e distância (setor L de `features.py`) | idem |
| Anel | 5–15 e 15–40 km, por setor: máximo, média e fração molhada em 60 min | idem |
| IFS | soma prevista por janela da última rodada Single Runs publicada, e a idade da rodada (h) | V57; `bases.janela_numerica` |
| Tempo | hora e mês (seno e cosseno, hora local) | — |
| Disponibilidade | fração de estações válidas, estações próximas válidas, IFS presente | — |

Ensembles, satélite e radar **não entram**.

O IFS em vizinhança 3 × 3 também não entra: a fase 5 não gravou a grade (ADR 0048), então só há o ponto. O IFS de antes
de 12/11/2024 é hindcast do 49r1 (quebra de série da V57). Entra assim, com a flag `ifs_hindcast`.

## 3. Modelo

- LightGBM, um por janela:
  - regressão por quantis: P10, P50 e P90, um modelo por quantil;
  - um classificador por limiar: 5,4 mm em 10 min, 10 mm/h e 25,15 mm em 60 min.
- Os classificadores são calibrados com regressão isotônica nas previsões fora do bloco (seção 1).
- Os quantis são ordenados depois da predição (`metricas.ordenar_quantis`).
- Semente 42. Hiperparâmetros fixos, escritos no `metadata.json` antes de treinar. Não há busca de hiperparâmetros.
- O limiar de aviso de cada classificador é o de maior CSI nas previsões fora do bloco.

## 4. Critérios por janela

Os critérios são os do plano, com as métricas do ADR 0049 e IC 95% por bootstrap em blocos de dia.

- **Todas as janelas:**
  - ganho de pinball sobre a persistência com IC acima de zero;
  - a faixa P10–P90 cobre 80% ± 5% nas linhas com chuva medida ou observada (y > 0 ou `p_60` > 0), com a cobertura geral
    relatada ao lado (seção 7, ponto 2);
  - a faixa cobre pelo menos 60% nas horas com ≥ 10 mm/h (seção 7, ponto 1).
- **0–1 h:**
  - antecedência mediana ≥ 30 min nos eventos de ≥ 10 mm/h (seção 7, ponto 1). A antecedência é medida como no ADR 0049,
    com o limiar de 10 mm/h no lugar dos 25,15 mm;
  - não mais falsos que o rain_v3;
  - SEDI maior que o do rain_v3.

  A chuva forte (≥ 25,15 mm em 60 min) é só relatada, como descrição.
- **1–2 h:** BSS > 0 contra a climatologia para ≥ 10 mm/h, com IC acima de zero.
- **2–4 h:**
  - BSS > 0;
  - BSS melhor que o do IFS bruto. Se não bater o IFS, a janela publica o IFS calibrado.
- **Desempate:** a janela em que o rain_v2 não ganhar da melhor base publica a base.

## 5. Ablação e explicação (fase 8)

- SHAP por janela, com o peso dos olheiros e do IFS em cada uma.
- Ablação sem olheiros e sem IFS, com o mesmo protocolo.

## 6. Saídas

- `projeto-mapi-ai/models/rain_v2/` com `metadata.json`: sha256 dos dados, entradas, commit, semente, versões e cortes.
- `reports/rain_v2/`.

## 7. Mudanças em relação ao plano (adotadas pelo Lucas em 2026-12-13)

A fase 6 mostrou números que tiravam o poder de três critérios do plano.

1. **Chuva forte tem 2 eventos no treino.** Os critérios "antecedência mediana ≥ 30 min" e "cobertura ≥ 60% nas horas
   com chuva forte" ficam decididos por 2 eventos no treino e pelos de 2026 no teste, que ainda não foram contados.
   Adotado: a antecedência e essa cobertura são medidas em ≥ 10 mm/h, que tem 33 eventos, e a chuva forte é só
   relatada.
2. **A cobertura de 80% é dominada por horas secas.** Com y = 0 e P10 = 0, a climatologia cobre 92%.
   Adotado: a cobertura é medida só nas linhas com chuva medida ou observada (y > 0 ou `p_60` > 0), e a geral é
   relatada ao lado.
3. **O alvo troca de estação** (Areias em 2024, Imbiribeira em 2025, por causa do QC).
   Adotado: as métricas são relatadas por estação do alvo, sem mudar o critério.
