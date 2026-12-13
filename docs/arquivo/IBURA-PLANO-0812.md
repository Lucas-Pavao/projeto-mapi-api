# Ibura (Av. Recife) — o plano do relatório de 05/12 contra o que o MAPi já tem (onda 18)

- Data: 2026-12-05. Pedido do Lucas: "vamos fazer o que é dito aqui", sobre o relatório de pesquisa colado na sessão ("MAPi –
  Ibura (Av. Recife): o que falta para ter uma previsão mínima e explicável, e onde buscar os dados").
- Regra: o que o relatório afirma e não foi conferido aqui está marcado "(relatório)". O que foi medido tem a fonte.

## 1. O que o relatório pede e onde ficou

| Item do relatório | Situação | Onde |
|---|---|---|
| `restart: unless-stopped` e healthcheck | **feito.** A pilha ficou parada de 01/12 18h53 a 05/12 ~14h UTC com `restart: no` | `docker-compose.yml`; PROGRESSO |
| Tirar Ibura do "SEM DADOS" | **feito.** A causa era a cadência horária do Cemaden com tempo seco, não falta de estação | ADR 0037, emenda 2 |
| Fallback mais próxima → máximo a 10 km → Open-Meteo | **não feito, de propósito.** Ibura tem 7 estações a até 5 km; todas têm a mesma cadência | ADR 0037, emenda 2 |
| Unir os 37 ponto-dias com o catálogo de notícias | **feito como catálogo à parte, não como rótulo.** A regra do pipeline fixa o rótulo da Defesa Civil | `docs/estudos/ibura-v0/CATALOGO-EVENTOS-IBURA.md` |
| Corrigir a coluna de ocorrência "falsa nas 4.408 linhas" | **diagnosticado.** `occurrence_point_match` está vazia no `mapi_db`. A coluna `ckanOccurrenceSameDay` sai falsa por isso, não por erro no CKAN. Os índices usam o casamento a 2 km em Python | seção 3 |
| "Ibura v0" (logística chuva × maré prevista + chuva 72 h) | **feito, resultado negativo** | `PRE-REGISTRO-IBURA-V0.md`; `projeto-mapi-ai/reports/ibura_v0/` |
| Escada de antecedência em 3–4 eventos | **feito em 8 eventos** | mesmo relatório, seção 5 |
| Ramo determinístico maré/bombas com limiar 1,86 m | **descartado pelo número:** 1,86 m fica abaixo da mediana da preamar | mesmo relatório, seção 4 |
| Bucket revisado `Q_out = Q_bomba + Q_gravidade(nível − maré)` | **já existia** (Fase 15: regras A, B, D e choque "uma bomba parada") | `projeto-mapi-ai/reports/fase15/checagem_ibura.md` |
| Arquivar 156/SEDEC a cada 15 min | **feito, mas os feeds estão parados** desde 2021–2025 | `docs/extratos/ckan-dados-vivos.md`; V54 |
| LAI à EMLURB (bombas), SEDEC/COP/CTTU, Waze, APAC (radar e avisos) | **rascunhos** 12 e 13 novos; 10 ampliado; 05 e 06 já existiam. Nada enviado | `docs/pedidos/` |
| REDEMET, GOES GLM, pySTEPS, PE3D/HAND multiponto, IDF | **fora até 08/12.** O radar da APAC já falhou na conferência (acerto 0,06) | `docs/arquivo/APRESENTACAO-0812.md`, seção 3 |

## 2. O que os números dizem

1. **A maré não aparece no rótulo de hoje.** Na v0-A, a razão de chances por +0,5 m de maré máxima nas 6 h seguintes é
   0,70 (IC95 0,28 a 2,07). A v0 fica abaixo da regra de 25 mm em 6 h em PR-AUC: diferença −0,042, IC95 [−0,095; −0,001]
   (`ibura_v0.json`).
2. **O rótulo não consegue mostrar a maré.** Os 38 positivos caem em 18 dias da cidade inteira, todos com ≥ 19,7 mm em 6 h.
   Não há dia seco. Com rótulo diário a 2 km, um mecanismo que muda a cada ~6 h não aparece. Isso não prova que a maré não
   importa.
3. **"Alagamento só de maré" não tem caso no catálogo.** O 24/04/2026 teve 92 mm nas 24 h anteriores e uma preamar comum
   (1,86 m, abaixo da mediana de 2,10 m). O único dia seco (11/07/2022) é falha de bomba, com maré comum.
4. **A R60 (candidata principal de 2027) disparou em 2 de 7 eventos com chuva do catálogo**, e a regra de 6 h em 6 de 7. Os
   alagamentos de Ibura no catálogo vêm de chuva longa e moderada. É exploratório e não muda o pré-registro de 2027, mas
   pesa quando o Lucas e o orientador fecharem os [fechar].
5. **A antecedência continua a mesma:** a regra dispara com a chuva caindo. O `rain_v1` dá ~20 min (mediana) para chuva
   forte. A maré é a única entrada com horas de antecedência, mas sem efeito medido.

## 3. A coluna "falsa" da planilha de eventos

- `GET /api/analise/eventos-chuva` marca `ckanOccurrenceSameDay` pela tabela `occurrence_point_match` (linkage do export).
- Em 05/12, `SELECT count(*) FROM occurrence_point_match` = 0, com 225 ocorrências em `flood_occurrence` (2021-05-13 a
  2024-06-25, todas geocodificadas).
- A extração de 09/11 usou o raio de 500 m. A seção 2 da `EVENTOS-DE-CHUVA.md` já registrava 0 casamentos depois da nova
  geocodificação.
- **Não recarreguei.** A coluna é de validação ("não calibrar o limiar", aviso do próprio endpoint), e o rótulo de calibração
  dos índices é o casamento a 2 km em Python (`projeto-mapi-ai/mapi_ai/calibracao.py`). Para preencher, é preciso rodar o
  casamento com um `linkage_config` de 2 km, que é uma decisão de critério (ADR 0025 propõe faixas de 250 a 600 m). Fica para o
  Lucas.

## 4. Para a apresentação de 08/12

Uma frase: "Em Ibura, o rótulo diário da Defesa Civil só enxerga chuva longa; a maré e as bombas precisam de rótulo com hora e
do registro de operação da estação, que estão pedidos por LAI."
