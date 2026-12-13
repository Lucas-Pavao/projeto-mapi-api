# 0007 — Contrato de predição entre IA, backend e front

- Status: **aprovado** (2026-10-10). Pontos 1–3 aprovados primeiro e os itens antes marcados [aprovar] aprovados pelo Lucas na pergunta 13.
- Data: 2026-10-10
- Decisores: Arquiteto (autor), checkpoint Máximo, Lucas
- Tarefa: F2-ARQ-02 · matriz item 7
- Checkpoint: v2 **APROVADA** em 2026-10-10 com 3 ressalvas, todas aplicadas (fonte de `lastValidIssuedAt` = ciclo de coleta; prazo e log do `.catch`; log de `featureId` desconhecido).
- Histórico: a v1 foi reprovada no checkpoint Máximo (7 motivos: ordem de implantação quebrava o front, campo de tempo ambíguo, faltava regra de coerência, nomes internos de feature iam para a tela, faltavam marcações [aprovar], a opção A foi tratada de forma superficial, faltava a fonte da última previsão válida). Esta v2 responde a todos.

## Contexto
Medido na Fase 1 (`docs/CONSISTENCIA-ENTRE-REPOS.md` §1–2):
- O enum de risco diverge. A IA emite `LOW/MEDIUM/HIGH`; o backend repassa `String` com o comentário `EXTREME`
  (`FloodPredictionResponseDTO.java`); o front trata `CRITICAL` (`MapView.tsx:390`), que ninguém emite.
- Em falha, o backend devolve `floodProbability = 0.0` (`FloodPredictionServiceImpl.java:54-60`). O front mostra "0%", e `UNKNOWN` aparece com 3 cores diferentes.
- O zod do front exige `floodProbability: z.number()` e `riskLevel: z.string()` (`floodPointResponse.schema.ts:17-18`).
- Não há `modelVersion`. O front exibe "Neural Engine v2.4" fixo no código. `message` leva o texto da exceção interna até o cliente.
- O backend imputa 0.0 em chuva, maré e rio sem declarar. `estimatedTimeToEvent` nunca é preenchido.

## Opções consideradas
### A — Manter `String` livre e o 0.0, acrescentando um flag `degraded: true`
A favor: não quebra nenhum consumidor. Contra: o consumidor que ignora o flag continua mostrando "0%",
que é exatamente o defeito de hoje. Três componentes do front já tratam o mesmo campo de três jeitos
(F1-F2-04), então confiar que todos leiam o flag repete a causa do problema.
### B — Enum fechado + `null` em falha + campos de degradação explícitos, com implantação compatível
A favor: zod e compilador barram valor inválido; falha deixa de ter forma de previsão. Contra: exige
ordem de implantação cuidadosa nos três repositórios.
### C — Versionar a rota (`/v2/...`) e manter a v1
Contra: o único consumidor é o próprio front. Manter duas versões não paga o custo.

## Decisão
**B**, sem nova rota. O contrato abaixo é o canônico. Mudança futura passa por este ADR e pelo `docs/openapi/`.

### 1. Enum (aprovado)
`RiskLevel = LOW | MEDIUM | HIGH | UNKNOWN`. `UNKNOWN` = não há previsão válida, e **não** é risco baixo.
`CRITICAL` e `EXTREME` saem. **A IA nunca emite `UNKNOWN`**: quem atribui `UNKNOWN` é o backend.

### 2. Regras de coerência (valem para todo payload)
| Se `riskLevel` é… | então |
|---|---|
| `LOW`/`MEDIUM`/`HIGH` | `floodProbability` ∈ [0, 1], não nula; `modelVersion` não nula; `issuedAt` não nula; `degradationReason = null` |
| `UNKNOWN` | `floodProbability = null`; `degradationReason` não nula; `horizonHours`, `validUntil` e `modelVersion` podem ser `null` |

A classe vem dos limiares do modelo. A **IA** aplica os limiares e grava esses limiares no
`metadata.json` do artefato (skill ml-pipeline §7). O backend não recalcula a classe; valida só o
enum, a faixa e a coerência acima. Payload incoerente da IA vira `UNKNOWN` com `AI_ERROR`.

### 3. IA → backend (`POST /v1/predict/flood`, snake_case)
```json
{
  "flood_probability": 0.42,
  "risk_level": "MEDIUM",
  "model_version": "xgb-h3-2026.11.0+a1b2c3d",
  "horizon_hours": 3,
  "issued_at": "2026-10-10T12:00:00Z",
  "top_contributors": [{"feature_id": "tide_height_t1", "contribution": 0.18}],
  "imputed_features": ["river_level"]
}
```
- `model_version`: obrigatório (aprovado). Até haver artefato versionado (Fase 4), a IA envia
  `"unversioned"` **[aprovar]**.
- `horizon_hours`, `top_contributors` e `imputed_features` são opcionais até a Fase 4 **[aprovar]**.
- Dado insuficiente: a IA responde **422** `{"detail": "...", "missing_features": ["..."]}` em vez
  de um 0.0 **[aprovar]**.

### 4. Mapeamento de falha no backend
| Situação | `riskLevel` | `degradationReason` |
|---|---|---|
| IA responde 422 | `UNKNOWN` | `INSUFFICIENT_DATA` |
| Timeout de leitura | `UNKNOWN` | `AI_TIMEOUT` |
| Conexão recusada ou circuit breaker aberto | `UNKNOWN` | `AI_UNAVAILABLE` |
| 5xx, corpo inválido ou payload incoerente | `UNKNOWN` | `AI_ERROR` |

O texto da exceção vai só para o log. `message` é um texto fixo por motivo, em português.

### 5. Backend → front (`FloodPredictionResponseDTO`, camelCase)
| Campo | Tipo | Regra |
|---|---|---|
| `riskLevel` | `RiskLevel` | aprovado |
| `floodProbability` | `number \| null` | aprovado; ver §2 |
| `modelVersion` | `string \| null` | aprovado. Ao cliente vai só a parte semântica (`xgb-h3-2026.11.0`); o hash git fica no log e na auditoria **[aprovar]** |
| `issuedAt` | ISO-8601 UTC com `Z` | instante em que a previsão foi emitida, ou em que a tentativa falhou, se `UNKNOWN` **[aprovar]** |
| `horizonHours` | `number \| null` | **[aprovar]** |
| `validUntil` | ISO-8601 UTC \| `null` | `issuedAt + horizonHours`: fim da janela prevista; `null` se `UNKNOWN` **[aprovar]** |
| `degradationReason` | `INSUFFICIENT_DATA \| AI_TIMEOUT \| AI_UNAVAILABLE \| AI_ERROR \| null` | **[aprovar]** |
| `lastValidIssuedAt` | ISO-8601 UTC \| `null` | `issuedAt` da última previsão `SUCCESS` do ponto em `flood_predictions` (consulta indexada por ponto + timestamp); `null` se nunca houve **[aprovar]** |
| `contributors` | `{featureId, label, contribution}[]` | `label` vem de um **catálogo fixo** em português no backend (ex.: `tide_height_t1` → "Maré prevista na próxima hora"). `featureId` fora do catálogo vira "Outro fator" e o backend registra `WARN` com o id desconhecido (catálogo desatualizado). Vazio até a Fase 4 **[aprovar]** |
| `imputedFeatures` | `{featureId, label}[]` | mesmo catálogo; vazio se nada foi imputado **[aprovar]** |
| `estimatedTimeToEvent` | `string \| null` | obsoleto; segue `null`; remoção exige aprovação |
| `message` | `string \| null` | texto fixo por motivo; nunca o texto da exceção |

HTTP: `POST /api/flood-predictions` responde 201 também em falha. Proposta: 200, inclusive para
`UNKNOWN`, porque é resposta válida e não recurso criado **[aprovar]**.

### 6. Exibição no front **[aprovar — decisão de UX para a Defesa Civil]**
`UNKNOWN` → estado neutro "Previsão indisponível", com o motivo legível e "Última previsão válida:
<`lastValidIssuedAt` em America/Recife>". Nunca usa cor de risco nem porcentagem. Todo instante é exibido
em America/Recife (ADR 0001), com a janela "previsão para até <`validUntil`>".

### 7. Efeitos colaterais **[aprovar — muda o que é persistido]**
`GET /api/pontos/{slug}` e os cliques no mapa deixam de gravar em `flood_predictions` (F1-B2-25,
F1-F2-06): ler não escreve. **Quem prevê passa a ser o ciclo de coleta**: ao fim de cada ciclo do
`SensorCollectionTask`, um passo agendado (no pool `taskExecutor`, sem bloquear o agendador) pede uma
previsão por ponto ativo e grava em `flood_predictions`, o que está alinhado ao `agents.md` §4.1. O GET devolve a
última previsão gravada do ponto, sem chamar a IA. Assim `lastValidIssuedAt` fica tão atual quanto o
ciclo de coleta. Se a IA estiver fora por muitos ciclos, o campo envelhece de propósito: é isso que o
operador precisa ver. O `POST` explícito continua existindo para cenários. Ela não entra nos resultados da dissertação (decisão de 2026-10-10).

## Ordem de implantação (compatível, sem janela de quebra)
1. **Front primeiro**: zod tolerante, com `floodProbability: z.number().nullable()`; `riskLevel` como
   `z.enum([...])` com `.catch('UNKNOWN')`, para que um valor antigo não derrube o painel; campos novos
   `optional()`; estado `UNKNOWN` próprio. Funciona com o backend atual e com o novo.
2. **Backend**: enum, `null` em falha, campos novos e fim da gravação no GET. O front do passo 1 já aceita.
3. **IA (Fase 4)**: `model_version` real, 422, `contributors`. O backend do passo 2 já aceita a ausência.
4. Depois que os três estiverem no ar, **até o fim da Fase 4**: o zod do front aperta (sai o
   `.catch`) e `estimatedTimeToEvent` é removido, com aprovação. Durante a transição, cada vez que o
   `.catch('UNKNOWN')` disparar, o front registra `console.warn` com o valor recebido, e o backend
   tem teste de contrato que impede emitir valor fora do enum. Assim a coerção não esconde um bug.

## Consequências
- Medidas: tratamentos visuais de `UNKNOWN` (3 → 1); valores de enum fora do glossário (2 → 0);
  falha exibida como "0%" (sim → não); gravações em `flood_predictions` por GET (1 por chamada → 0).
- Novo artefato: catálogo `featureId → label` versionado com o glossário (`docs/sistema/GLOSSARIO.md`).
- Testes de contrato: backend (coerência §2 e mapeamento §4) e front (zod aceita o payload antigo e o novo).

## Condições que reabririam a decisão
Necessidade de um quarto nível de risco com protocolo próprio da Defesa Civil: ele entra no enum por
este ADR, não por código.

## Emenda 1 (2026-10-11) — estado de validação do modelo (REVISAO-CRITICA RC-03)

- Contexto: o `riskLevel` exibido no painel vem de artefatos sem metadata (`model_version = "unversioned"`), e a
  avaliação pré-registrada F1 (`docs/estudos/avaliacao-f1/RESULTADOS-AVALIACAO-F1.md`) foi inconclusiva. Exibir a classe como previsão
  confiável não se sustenta em banca.
- Decisão: `FloodPredictionResponseDTO` ganha `modelValidationStatus: NOT_VALIDATED | VALIDATED` (padrão
  `NOT_VALIDATED`; só vira `VALIDATED` por ADR que cite uma avaliação pré-registrada positiva). A IA pode enviar
  `model_validation_status`; ausente = `NOT_VALIDATED`. O front, com `NOT_VALIDATED`, mostra "Previsão
  experimental — modelo não validado" junto da classe, e a legenda explica o significado.
- Compatibilidade: campo novo e opcional; o front tolera a ausência (trata como `NOT_VALIDATED`).
- Decisor: Arquiteto, pela autorização durável do Lucas.

## Emenda 2 (2026-11-15) — limiares, fonte da chuva e aviso de dado sintético (IN1165, Etapa 8)

- Contexto: o modelo `xgb_v2` (projeto-mapi-ai, `docs/handoff/etapas1a7.json`) foi treinado com rótulo **sintético**
  (0 ocorrências de alagamento a 500 m dos pontos e nenhuma com hora). Os limiares LOW/MEDIUM/HIGH passaram a ser
  escolhidos na validação e gravados em `models/metadata.json` da IA (MEDIUM 0,0159 e HIGH 0,2441).
- Decisão, só por adição:
  - a IA envia `thresholds {medium, high, source}`, `rain_source`, `training_data`, `synthetic_warning` e
    `top_contributors[].value/unit`;
  - o backend repassa como `riskThresholds`, `rainSource`, `trainingData`, `syntheticWarning` e
    `contributors[].value/unit`, e grava tudo em `flood_predictions.model_info` (V26), para as leituras (GET, série,
    SSE) devolverem a mesma etiqueta;
  - `trainingData = SYNTHETIC` sem texto da IA recebe um aviso padrão do backend: risco sintético nunca circula sem
    etiqueta.
- Limiar num lugar só: o metadata da IA. O backend e o front não têm corte próprio; o `app.py` da IA mantém 0,5/0,8
  apenas para o artefato legado, sem metadata.
- Compatibilidade: todos os campos são opcionais; previsões antigas voltam com eles nulos.
- Decisor: Claude, pela autonomia da revisão (registrado no PROGRESSO).

## Emenda 3 (2026-11-16) — chuva da previsão ao vivo pela série medida (modelo v3, etapa A1)

- Status: aprovado (decisão do Lucas no prompt do modelo v3, 2026-11-16: "aprovo a troca da chuva da previsão ao vivo para a série da PED, com lacuna declarada como imputada")

**Contexto.** A previsão ao vivo mandava ao modelo os acumulados do Open-Meteo (`MapiServiceImpl.withLiveRain`) e, como "chuva agora", o maior valor dos sensores ao vivo próximos, com 0,0 quando não havia sensor. O `xgb_v2` foi treinado com a chuva medida do ponto (ADR 0022); com reanálise no lugar, a PR-AUC de teste caiu de 0,764 para 0,318 (`projeto-mapi-ai/reports/metrics.csv`). O 0,0 fabricado dizia "não choveu" onde o certo é "não sei".

**Decisão.**

1. **Montagem** (`PointRainInputService`): por hora, o maior valor entre as estações válidas a até 5 km (`mapi.ingestion.sensor-linkage-radius-m`), com a regra da `chuva-ponto-v4`:
   - estações = canônicas ancoradas na PED (as do treino). Estação só da coleta ao vivo não entra: não tem checagem mensal e o modelo nunca a viu;
   - valor da hora por estação = PED se houver; senão a coleta ao vivo da mesma estação física (ADR 0023). A hora mais recente vem do ao vivo, que chega antes;
   - pico isolado sai da hora (`RainSpatialCheck`); estação `FAIL` ou `OFFLINE` no mês da hora fica fora. Mês ainda sem checagem usa a do mês anterior; sem nenhuma, a estação conta como válida.
2. **Divergência PED × ao vivo, medida antes de ligar** (2026-11-16, horas com fim de 2026-11-08 01:00 a 2026-11-16 10:00 UTC, consulta em `docs/extratos/sql/divergencia-ped-aovivo.sql`): 1 640 horas-estação com valor nas duas fontes, em 23 estações; 0 divergentes acima de 0,5 mm (0,00%, limite de 5%). Ressalva: a semana foi seca; só 4 dessas horas tiveram chuva (0,8 mm no total nas duas fontes). A medida não cobre chuva forte e precisa ser repetida depois de um evento.
3. **Lacuna nunca vira zero.** Hora sem valor vai como `null` no pedido à IA e o id da entrada entra em `imputedFeatures`. Acumulado de N h com qualquer hora sem valor é ausente, como em `point_rain_accum_v`.
4. **Hora de referência.** A "chuva agora" é a da última hora fechada. Se ela ainda não tem valor e o fim da hora foi há menos de 30 min `[sem fonte]` (`prediction-rain.latency-grace-minutes`), a referência recua uma hora; `rainInput.hourEndUtc` e `ageMinutes` declaram isso.
5. **Regra de degradação.** Sem a chuva da hora de referência e sem o acumulado de 3 h, a previsão é `UNKNOWN` com `INSUFFICIENT_DATA`, sem consultar o modelo. Como o acumulado de 3 h contém a hora de referência, a regra equivale a "hora de referência ausente". Fica assim até a etapa B2 (modelo treinado com lacunas) dizer se dá para prever sem a hora atual; a revisão entra aqui.
6. **Open-Meteo fora da previsão.** O fallback existe (`prediction-rain.reanalysis-fallback-enabled`), desligado por padrão; ligado, a resposta declara `rainSource = REANALYSIS_FALLBACK`.
7. **Resposta, por adição:** `rainSource` passa a dizer a chuva que entrou na previsão (`MEASURED` ou `REANALYSIS_FALLBACK`), e `rainInput` traz `hourEndUtc`, `latestReadingUtc`, `ageMinutes`, `validStations` e, por entrada, `valueMm` (nulo = ausente), `hours`, `hoursWithValue` e as estações (`stationId`, `name`, `source`) que forneceram as horas. Tudo gravado em `flood_predictions.model_info` (jsonb, sem migração).
8. **Transição.** O `xgb_v2` em serviço recusa chuva nula na validação do FastAPI (422 sem `missing_features`). Com entrada de chuva declarada ausente, o backend trata esse 422 como `INSUFFICIENT_DATA`, não `AI_ERROR`. Até o v3 entrar, qualquer entrada de chuva ausente dá `UNKNOWN`.

**Consequências.** Melhor: a entrada do modelo é a do treino; ausência é declarada. Pior: mais `UNKNOWN` enquanto o v2 serve (lacuna em qualquer janela de 24 h); o retrato da rede custa uma consulta por série (≈ 70 consultas, reaproveitado por 5 min). `tide_level` e `river_level` continuam imputados com 0,0 declarado (fora do escopo desta emenda).

**Verificação.** `PointRainInputIntegrationTest` (6 testes): hora sem leitura vai ausente; todas as estações fora dá insuficiente; estação reprovada fica fora; ao vivo preenche a hora que a PED não tem e a PED vence na mesma hora; tolerância de latência.

## Emenda 4 (2026-11-16) — maré e rio ausentes vão ausentes (plano de melhorias, item P5)

- Status: aprovado (prompt do plano de melhorias de 2026-11-16, item 1.3)

**Contexto.** `MapiServiceImpl.orImpute` mandava 0,0 declarado para maré e rio ausentes. Maré de 0,0 m sobre o NR da DHN é um nível físico plausível (baixa-mar de sizígia), então o modelo não tinha como distinguir "não sei" de "maré baixa".

**Decisão.** Mesma regra da chuva (emenda 3): maré e rio ausentes vão como `null` no pedido à IA e entram em `imputedFeatures`. A regra de degradação passa a contar a maré: **sem maré, a previsão é `UNKNOWN` com `INSUFFICIENT_DATA`, sem consultar o modelo** (o v2 e o v3 têm a maré como entrada obrigatória). O rio não entra no modelo em uso e não muda a regra.

**Verificação.** `PredictionSideEffectsIntegrationTest.semMare_viraUnknownSemConsultarOModelo_eMareNaoViraZero`; o pedido leva `river_level = null`, não 0,0.
