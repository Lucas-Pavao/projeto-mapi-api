# 0049 — Rótulos, bases e métricas do rain_v2 por janela

- Status: proposto
- Data: 2026-12-13
- Decisores: Claude (autor), Lucas
- Tarefa: Onda 20, fase 6 (rótulos e bases de comparação)

## Contexto

O rain_v2 prevê a chuva de Ibura em quatro janelas de 1 h, de 0–1 h a 3–4 h, a cada 10 min. O plano (fase 6) pede o
alvo pela série do ponto (MAIS_PROXIMA, ADR 0037), só com leituras válidas no QC da fase 4 (ADRs 0041 a 0047). Pede
também as bases e as métricas por janela. Cinco detalhes não estavam escritos:

1. Qual nível do QC tira a leitura do alvo.
2. Se o acumulado e o máximo de 10 min vêm da mesma estação.
3. O que "≥ 25,15 mm em 60 min" quer dizer numa janela de 60 min.
4. Como medir a antecedência do aviso.
5. Como calcular o CRPS com só três quantis.

Código: `projeto-mapi-ai/mapi_ai/rain_v2/` (fonte: Lucas-Pavao/projeto-mapi-ai, PR da fase 6).

## Opções consideradas

### A — Tirar do alvo só o nível ERRO
A favor: perde menos dado. Contra: mantém leituras de estação entupida (FORA_DO_ALVO), que o ADR 0047 já tira do alvo.

### B — Tirar SUSPEITA, FORA_DO_ALVO e ERRO; INFO continua
A favor: segue os níveis da fase 4. INFO (intervalo longo, duplicada) não indica valor errado. Contra: a estação do alvo
troca ao longo do tempo (Areias em 2024, Imbiribeira em 2025).

### C — Interpolar a leitura reprovada pelas vizinhas
Contra: inventa alvo, e o plano diz "nada é apagado", não "tudo é preenchido".

## Decisão

Opção B, com estas regras:

- **Alvo:** na janela (t + k h, t + (k + 1) h], vale a estação mais próxima, a até 5 km, que:
  - tem leitura nos 70 min antes do início e do fim da janela (a regra de `features.grid`);
  - não tem leitura SUSPEITA, FORA_DO_ALVO ou ERRO dentro da janela.

  Essa estação dá o acumulado **e** o máximo de 10 min. Sem estação assim, o alvo é NaN: a lacuna não vira zero.
- **Limiares:** "25,15 mm em 60 min" e "10 mm/h" são o acumulado da própria janela de 60 min. "5,4 mm em 10 min" é o
  máximo de 10 min da janela.
- **Antecedência (chuva forte, janela 0–1 h):**
  - O evento é a chuva forte agrupada a 6 h (ADR 0017).
  - T é o fim do primeiro período de 60 min com ≥ 25,15 mm.
  - O aviso conta se sair em [T − 60 min, T]; a antecedência é T menos o primeiro aviso.
  - Evento sem aviso conta como a pior antecedência possível na mediana.
- **CRPS:** 2 × a média dos pinballs de P10, P50 e P90. É uma aproximação, igual para todos os modelos comparados.
  Numa previsão de valor único, ela dá exatamente o erro absoluto.
- **Bases:**
  - persistência: a última hora sem QC, como estava em t;
  - climatologia: por mês e hora local, ajustada só no treino;
  - IFS Single Runs: a última rodada com `issued_before_utc` ≤ t, com a hora do modelo pesada pela fração dentro da
    janela;
  - modelos da V42: mesma regra, mas só têm rodadas desde 11/2026;
  - rain_v3: fora da amostra, só na janela 0–1 h e nas horas cheias.
- **Teste fechado:** o código recusa montar linhas de 2026 até o ok da fase 8.

## Consequências

- O alvo do rain_v2 e o do rain_v3 diferem: o do rain_v3 não tem o QC. O rain_v3 é medido aqui contra o alvo do rain_v2.
- A persistência supõe que a leitura de t chegou em t, o que a favorece. A PED não guarda o instante de chegada.
- Os números da fase 6 (`projeto-mapi-ai/reports/rain_v2/RELATORIO-FASE6.md`) mostram que a calibração de out–dez/2025
  tem 0 eventos de 10 mm/h e de chuva forte, e que o treino tem só 2 eventos de chuva forte. Isso vai para o
  pré-registro da fase 7, com o Lucas.

## Condições que reabririam a decisão

- A PED passar a guardar o instante de chegada (persistência as-of de verdade).
- Uma versão nova do QC (`qc-pluv-2`) mudar os níveis.
- O pré-registro da fase 7 escolher outro limiar ou outra regra para a antecedência.
