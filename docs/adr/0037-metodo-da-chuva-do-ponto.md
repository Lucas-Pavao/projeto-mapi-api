# 0037 — Método da chuva do ponto: mais próxima válida e IDW ao lado do máximo

- Status: **aprovado** pelo Lucas em 30/11/2026: o padrão passa a `MAIS_PROXIMA` no ciclo do alerta, na conferência diária e na
  exportação. Vale a partir do implante; cada ciclo grava o método em `alert_point_cycle.rain_method` (V50).
- Data: 2026-11-30
- Decisores: Claude (autor), Lucas
- Tarefa: O16-F15 (etapa chuva)

## Contexto

O ADR 0022 escolheu, para a chuva do ponto, o maior valor entre as estações válidas a até 5 km. A favor, ele registrou que
essa é a leitura conservadora para risco. Contra, registrou que o máximo de várias estações tende a ser maior que a chuva de
qualquer uma delas. A série de 10 min aplica essa regra **a cada passo**. Com isso, a soma do dia junta picos de estações
diferentes.

Em Ibura, no dia 06/02/2023 (consulta ao banco de 30/11):

| Estação | Distância | Total do dia |
|---|---|---|
| 261160621A | 0,70 km | 98,4 mm |
| 261160609A | 2,05 km | 0,0 mm, com 28% do dia coberto |
| 261160615A | 3,44 km | 115,5 mm |
| 261160617A | 4,53 km | 80,1 mm |
| série de 10 min (máximo a cada passo) | — | **196,7 mm** |

Os 115,5 mm do catálogo do ADR 0034 são o total da estação mais chuvosa. Os 196,7 mm não são o total de estação nenhuma.

Na série atual, Ibura soma 6.957 mm em 2022 e entre 3.700 e 5.200 mm nos outros anos completos. A normal do Recife é de
2.155,5 mm por ano (INMET 1991–2020, `PRE-REGISTRO-AVALIACAO.md`, emendas).

A Fase 15 compara dias de ALERTA com dias de chuva forte, e as duas contagens dependem dessa série.

## Opções consideradas

### A — Manter o máximo a cada passo (ADR 0022)

- A favor: não muda nada no ar.
- Contra: infla o total e a contagem de chuva forte. Ponto com mais estações no raio parece mais chuvoso.

### B — Estação válida mais próxima que cobre o passo (`MAIS_PROXIMA`)

- A favor: é uma estação real por passo, com distância registrada, e soma o que uma estação mediu. Em Ibura, 06/02/2023 fica
  perto de 98 mm.
- Contra: perde um núcleo de chuva que caia entre o ponto e uma estação mais distante. Esse é o argumento do ADR 0022 contra a
  opção B dele.

### C — Média ponderada pelo inverso do quadrado da distância (`IDW`)

- A favor: usa todas as válidas e pesa a mais próxima.
- Contra: suaviza o pico, como a média. Fica como sensibilidade.

## Decisão

Os três métodos ficam no compositor (`PointRain10MinComposer.Metodo`). O raio, as checagens (mês reprovado, pico isolado,
quarentena) e o espalhamento de blocos são os mesmos nos três.

- **Configuração:** `mapi.alerta.rain.metodo-chuva-ponto` (variável `CHUVA_PONTO_METODO`), com padrão `MAXIMO`. Vale no ciclo
  do alerta e na conferência diária.
- **Exportação:** `GET /api/alerta/serie-10min.csv` aceita `metodo` e grava `station_km` e `metodo` em cada passo.
- **IDW:** potência 2; estação a menos de 10 m do ponto vale sozinha.

**Proposta de troca do padrão** (pede a decisão do Lucas): `MAIS_PROXIMA`, se a série nova passar nas conferências da etapa
chuva da Fase 15:

- Ibura em 06/02/2023 perto de 98,4 mm;
- totais anuais na ordem da normal;
- MAXIMO idêntico à série antiga.

## Consequências

- Com MAXIMO, nada muda. Um teste garante que a assinatura antiga e a nova dão o mesmo passo.
- O CSV ganha duas colunas no fim. Quem lê por nome de coluna, como `pd.read_csv` na IA, continua igual.
- O `rain_v1` foi treinado com o alvo "maior acumulado entre as estações a até 5 km" (`features.point_targets`). Trocar o
  padrão da série muda o estado do balde e a contagem de chuva forte, mas não a projeção. Para a projeção mudar, o `rain_v1`
  precisa de re-treino com o alvo novo (plano à parte).
- Mudar o padrão em produção quebra a série do modo sombra. O relatório separa antes e depois, como em toda quebra de série.

## Condições que reabririam a decisão

- Conferência de campo mostrar que a estação mais próxima perde núcleos de chuva que alagaram o ponto.
- Estação nova a menos de 1 km de algum ponto.

## Emenda 1 (30/11/2026) — aprovação

- **Decisão do Lucas:** trocar o padrão para `MAIS_PROXIMA`, com a troca registrada como quebra de série.
- **Números da checagem da Fase 15** (`projeto-mapi-ai/reports/fase15/checagem_ibura.md`):
  - com a mais próxima, os 5 pontos ficam entre 2.007 e 2.452 mm por ano (normal INMET 2.155,5); com o máximo, entre 3.614 e
    5.445;
  - Ibura em 06/02/2023: 98,4 mm;
  - dias de chuva forte por ano caem de 9,5–16,9 para 3,2–4,6.
- **Conferência:** com `MAXIMO` explícito, a série sai idêntica à antiga passo a passo (Ibura e CIn).
- **Fora da troca:** a série horária do ponto (`point_rain_hourly`, card de 3/6/24 h e eventos) continua no máximo. Os números
  que dependem da série estão em `docs/extratos/limiares-por-serie.md`.


## Emenda 2 (05/12/2026) — cadência seca do Cemaden no frescor do alerta

- **Problema:** de 28/11 a 01/12 18h53 UTC, os ciclos em `SEM_DADO` foram 56,3% em Ibura e em Mascarenhas, 64,5% no Derby e
  14,4% no CIn. Nesses quatro pontos, o motivo foi `LEITURA_VELHA` em 100% dos casos (fonte: query em `alert_point_cycle`,
  05/12). Jaboatão fica em `SEM_ESTACAO_VALIDA` (sem estação válida a 5 km), um problema à parte.
- **Causa:** com tempo seco, o Cemaden manda uma leitura por hora, com 0 mm cobrindo a hora anterior. Exemplo: Areias
  (261160621A), 30/11, leituras às 12h40, 13h40 e 14h40 UTC (`observation`, fonte `CEMADEN_PED`, intervalo de 1 h). A regra
  exigia leitura de até 15 min, então 45 de cada 60 min viravam "sem dado" em dia seco.
- **Decisão (Claude, pela autorização de 10/10; pedido do Lucas em 05/12: "tirar Ibura do SEM DADOS"):** com a janela de
  cancelamento seca (< 0,2 mm nos últimos 30 min), a leitura mais nova vale até **70 min**. É o mesmo limite que já separa
  `LEITURA_VELHA` de `SEM_ESTACAO_VALIDA`. Com chuva, continuam valendo os 15 min.
  - Config: `mapi.alerta.dry-cadence-minutes` (padrão 70; 0 volta à regra antiga). Código: `RainAlertRules.dryCadence`.
  - Testes: `RainAlertRulesTest` (seca a 40 min vira NENHUM; molhada a 40 min continua `LEITURA_VELHA`; seca a 75 min continua
    `SEM_DADO`; 0 mantém a regra antiga).
- **Risco aceito:** se a estação parar no meio de um período seco, o ponto mostra "sem chuva" por até 70 min, em vez de "sem
  dado". Com chuva, o Cemaden passa a mandar a cada 10 min, e a primeira leitura molhada volta a exigir os 15 min.
- **Modo sombra:** é uma mudança de regra antes do congelamento (`docs/estudos/validacao-2027/CONGELAMENTO-2027.md`). O relatório semanal separa
  antes e depois do implante, como na troca de método da emenda 1.
- **Fora daqui:** a R60 de 2027 é calculada depois, a partir da série de 10 min, e não usa o frescor. Não muda.
- **Não feito:** o fallback em cadeia do relatório colado (mais próxima → máximo de ≥ 2 válidas a 10 km → Open-Meteo). A causa
  não é falta de estação, já que Ibura tem 7 a até 5 km. Mais estações do mesmo Cemaden têm a mesma cadência, e o Open-Meteo
  é modelo, não medida.
