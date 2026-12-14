# Emenda 1 ao pré-registro do rain_v2

- Status: **aprovada pelo Lucas em 2026-12-14**. Fixada neste commit, antes do treino da `rain_v2.1`.

- Data: 2026-12-14
- Pré-registro original: `docs/PRE-REGISTRO-RAIN-V2.md` (api f94f81f). Ele não é apagado. O que esta emenda muda vale
  para a versão `rain_v2.1`, e o resultado da versão original fica relatado.
- Motivo: o treino avaliado fora do bloco (`projeto-mapi-ai/reports/rain_v2/RELATORIO-TREINO.md`, ia #46) falhou nos
  critérios de evento e de cobertura. O Lucas decidiu em 14/12 **não abrir o teste** e revisar o desenho.
- Esta emenda foi escrita **depois de ver os resultados fora do bloco do treino**. O teste de 2026 continua fechado,
  e é ele que dá o veredito.

## 1. O que os números mostram (treino, fora do bloco)

- **A faixa P10–P90 cobre 61% a 63% das linhas com chuva e 0% a 2% das horas com ≥ 10 mm/h.** Os quantis do LightGBM
  ficam estreitos quando chove.
- **Em 19 dos 33 eventos de 10 mm/h, o ponto estava seco na hora anterior** (`obs_soma_60` ≤ 0,2 mm em T − 60 min;
  conta sobre `models/rain_v2/previsoes.csv.gz` e o arquivo de rótulos).
  - Nesses eventos, o aviso com 30 min de antecedência depende só dos olheiros e do IFS.
  - A maior probabilidade calibrada de 10 mm/h antes desses eventos fica entre 0,001 e 0,115.
- **A probabilidade calibrada sai em degraus.** A isotônica sobre poucos positivos dá poucos valores distintos, e o
  limiar de aviso cai num degrau.

## 2. Mudanças propostas

1. **Faixa conforme (CQR, Romano et al. 2019), separada por regime.**
   - Os escores vêm das previsões fora do bloco do treino.
   - O P10 e o P90 são alargados para cobrir 80% em cada regime: "chovendo" (`p_60` > 0 ou olheiro com ≥ 0,2 mm em
     60 min) e "seco".
   - É o mesmo método do `mapi_ai/rain/cqr.py`, com os dois lados.
2. **Duas estratégias de desbalanceamento por classificador** (skill `mapi-ml-pipeline`, seção 5).
   - As duas são `scale_pos_weight` = 1 e `scale_pos_weight` = negativos ÷ positivos.
   - Fica a de menor Brier fora do bloco. No empate, com o IC do bootstrap contendo 0, fica a sem peso.
3. **Calibração de Platt no lugar da isotônica, em todos os limiares.**
   - No treino há poucos positivos: 183 linhas em 5,4 mm/10 min, 229 em 10 mm/h e 8 em 25,15 mm/h (fase 6). Com tão
     poucos, a isotônica dá degraus, e a curva de Platt é contínua.
   - O plano pedia isotônica. Esta é a mudança que mais se afasta dele.
4. **A antecedência em 10 mm/h é relatada em dois grupos:** eventos que começam com o ponto seco e eventos que começam
   já chovendo.
   - **O critério não muda.** Ele vale para os 33 eventos juntos, como foi aprovado.
   - O relato separado mostra se a falha vem do começo da chuva, que os pluviômetros não veem.

## 3. O que não muda

Dados, cortes, alvo, entradas, limiares, métricas, critérios e regra de desempate.

O teste é aberto uma vez só, e isso continua valendo. Se a `rain_v2.1` também falhar fora do bloco, o teste é aberto com
a versão que o Lucas escolher, e as duas ficam relatadas.
