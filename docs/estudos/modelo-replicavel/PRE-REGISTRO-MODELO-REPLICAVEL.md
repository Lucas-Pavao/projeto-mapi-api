# Pré-registro — modelo replicável gatilho × lugar × saída e o teste de deixar um ponto de fora (onda 19, etapas 4 e 5)

- Data: 2026-12-05 · Status: escrito **antes** de treinar e antes do resultado da etapa 3. Decisões do ponto A (Lucas, 05/12,
  "faça todos"): seção 5 de `docs/estudos/modelo-replicavel/2026-12-05-modelo-replicavel-design.md`.
- Contaminação: os 18 dias da Defesa Civil já foram olhados (ADR 0031, onda 18). Isto é calibração e teste de
  transferência entre pontos, **não** a validação de 2027.

## 1. Dados

- Ponto-dia, 5 pontos, de 01/09/2021 a 25/06/2024. Série `MAIS_PROXIMA` e o mesmo filtro de dia completo de
  `mapi_ai.ibura_v0.dataset()` (4.259 ponto-dias, 38 positivos).
- **Rótulo:** ocorrência "alagamento" do CKAN a ≤ 2 km do ponto no dia. Dia sem registro é "sem registro", não "não alagou".

## 2. Entradas (etapa 2: gatilho igual para todos; nada depende do nome do ponto)

| Entrada | Definição |
|---|---|
| `chuva_6h_mm` | maior chuva em 6 h móveis no dia |
| `suscetibilidade` | percentil (0–1) do descritor vencedor da etapa 3, pela ficha do ponto; 0,5 se a etapa 3 não achar descritor |
| `saida_m` | maré máxima prevista nas 6 h seguintes ao fim da janela de 6 h (NR) − (cota da rua + 0,821), cortada em −2 m. Abaixo de −2 m a maré não alcança a rua: é a categoria "sem saída para o mar" |

Também calculadas, só para as linhas de base: chuva de 1, 3 e 24 h e picos de 30 e 60 min.

## 3. Modelo (no máximo 3 coeficientes fixos)

- logit P = α + u_ponto + β₁·(chuva_6h/10) + β₂·(chuva_6h/10)·(suscetibilidade − 0,5) + β₃·saida_m.
- **Priors:**
  - u_ponto ~ Normal(0, 1²), escala fixa (sensibilidade: 0,5 e 2);
  - β ~ Normal(0, 2,5²);
  - α ~ Normal(0, 10²).
- **Ajuste:** máximo a posteriori (L-BFGS), sem peso de classe.
- **Ponto novo:** u = 0, a parte comum mais a ficha. Implementado em `predict_novo()` e testado.
- **Comparação:** EBM (`interpret`, `interactions=1`, semente 42) com as mesmas 3 entradas e sem efeito por ponto.

## 4. Teste de deixar um ponto de fora (etapa 5)

- **Treino:** os outros 4 pontos.
  - Cada **ocorrência** a ≤ 2 km do ponto de fora sai do rótulo de treino (decisão 1 do ponto A).
  - A etapa 3 não é refeita por rodada: ela não usa rótulo, e o lugar positivo mais perto de cada ponto de fora entra igual.
    Isto é um desvio declarado da regra "500 m" do prompt: com 28 lugares, tirar os próximos de cada ponto mudaria o
    vencedor só pelo acaso.
- **Teste:** o ponto de fora, só com a parte comum e a ficha.
- **Limiar:** o que, no treino, marca a mesma fração de ponto-dias que a regra "chuva de 6 h ≥ 25 mm" marca no treino.
- **Medidas no ponto de fora:**
  - Peirce (POD − POFD), POD, FAR e CSI, com Clopper-Pearson nas proporções;
  - falsos por ponto-mês;
  - PR-AUC;
  - diferença de Peirce para a regra de 6 h, com IC95 por bootstrap de dia (1.000, semente 42).
- **Linhas de base no mesmo ponto:**
  - regra 6 h ≥ 25 mm;
  - R60 (chuva em 60 min ≥ 25,15 mm no dia);
  - "nunca alerta".
  - O alerta único de hoje não tem reconstrução de 2021–2024 nesta série e fica de fora (declarado).
- **Critério de sucesso** (decisão 2 do ponto A):
  - em **pelo menos 3 dos 4 pontos com rótulo** (Ibura, Mascarenhas, Derby, CIn), o IC95 da diferença de Peirce
    (modelo − regra 6 h) cruza 0 ou fica acima, e os falsos por ponto-mês não passam de 1,5 vez os da regra;
  - em **Jaboatão** (sem rótulo), os falsos por ponto-mês não passam de 1,5 vez os da regra.
  - Passou → o modelo vai à sombra (etapa 6) como terceiro candidato de 2027. Não passou → resultado negativo, sem sombra.
- **Ordem do relatório:** Ibura primeiro.

## 5. Saídas

`projeto-mapi-ai/reports/replicavel/RELATORIO.md`, `replicavel.json`, `dataset_replicavel.csv` (o dataset ponto-dia com as
entradas, o rótulo e as linhas de base) e o artefato `models/replicavel/` com `metadata.json` (hash do dataset, entradas,
commit, semente e coeficientes).
