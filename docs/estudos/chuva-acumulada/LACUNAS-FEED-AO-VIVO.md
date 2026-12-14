# Onda 21, fase 3 — lacunas do feed ao vivo do Cemaden

- Data: 2026-12-14. Branch: `onda21/dado-ao-vivo`.
- Pergunta: por que o feed ao vivo (`CEMADEN`, espelho da APAC) não tem leitura em cerca de 45% das horas desde 08/11/2026
  (fonte: `docs/estudos/fuso-chuva/RESULTADO-FUSO-CHUVA.md` §3)?
- Estado: **causa parcial, com evidência documental; a medida no banco está pendente** (notebook desligado em 14/12, 17:20
  UTC). Nenhuma correção foi ao ar.

## 1. O que já se sabe

| Fato | Número | Fonte |
|---|---:|---|
| Horas com PED, 08/11 a 12/12 (Alto Mandu, Areias, Águas Compridas) | 808, 811, 806 | RESULTADO-FUSO-CHUVA §3 |
| Horas com ao vivo também | 445, 445, 443 | idem |
| Horas sem ao vivo | 363, 366, 363 (≈ 45%) | diferença das duas linhas |
| Nas horas em comum, soma ao vivo × PED | bate (ex.: Areias 11,4 × 11,4 mm) | idem |

Três estações a quilômetros umas das outras perdem quase **as mesmas** 363 a 366 horas. A causa é comum ao coletor, não
de estação. Isso enfraquece as hipóteses de estação calada e de quarentena por estação.

## 2. Como o coletor perde dado

`ApacCollectorServiceImpl.stageCemadenBlocks` (a cada 180 s, `APAC_CEMADEN_INTERVAL_MS`):

- o espelho `/cemaden/` da APAC traz uma janela móvel de cerca de 24 h (`docs/sistema/INGESTAO.md`, "Coleta");
- o coletor guarda, em memória, a última "Data-hora" entregue por estação e só entrega leitura mais nova que ela;
- ao subir a API a marca zera, e a janela inteira vai de novo. Isso recupera uma parada **de até ~24 h**;
- parada maior que a janela perde de vez o que saiu do espelho;
- leitura que chega ao espelho **depois** de uma mais nova da mesma estação fica abaixo da marca e é pulada.

## 3. Hipóteses e evidência

| # | Hipótese | Evidência até agora | Peso |
|---|---|---|---|
| a | Pilha parada (notebook desligado ou suspenso) por mais de ~24 h | 4 paradas registradas no PROGRESSO (tabela abaixo) | explica ~153 das ~365 h |
| b | Leitura atrasada ou fora de ordem, pulada pela marca | nenhuma ainda; o código permite | a medir |
| c | Quarentena ou `live_qc_drop` | a perda é igual em 3 estações, o que não combina com QC por estação | baixo |
| d | O espelho não tem a leitura | a medir (duas fotos do espelho contra o banco) | a medir |
| e | Limite de requisições da APAC | sem registro de 429 no PROGRESSO; a medir nos logs | a medir |
| f | Agendador preso (uma thread) | 09:03–09:26 de 10/12 (corrigido no PR #106); parada curta é recuperada pela janela | ≈ 0 h perdidas |

Paradas registradas (fonte: `.claude/mapi/PROGRESSO.md`, operações de 29/11, 30/11, 01/12 e 05/12, e validação de 10/12; início da primeira em `docs/estudos/validacao-2027/CONGELAMENTO-2027.md`):

| Parada | Duração | Perdido pelo feed (duração − ~24 h) |
|---|---:|---:|
| ~24/11 01h a 28/11 12h UTC | ~107 h | ~83 h |
| 28/11 16h31 a 29/11 19h47 UTC | 27,3 h | 3,3 h |
| 30/11 23h47 a 01/12 11h29 UTC | 11,7 h | 0 h |
| 01/12 18h53 a 05/12 ~14h UTC | 91,1 h | 67,1 h |
| 30/11 13h09 a 13h12 e 10/12 09h45 a 10h18 UTC | < 1 h | 0 h |
| **Total** | **~238 h** | **~153 h** |

Leitura: as paradas registradas explicam cerca de 42% das horas perdidas (~153 de ~365 h). Se o espelho guardar menos
de 24 h, explicam até 65% (~238 h). Sobram, no mínimo, cerca de 130 h sem causa registrada. Pode ser parada não registrada
(antes de 24/11 o PROGRESSO não anota operação) ou a hipótese b.

**A PED preenche depois?** Sim. A carga periódica da PED (ADR 0021, emenda de 16/11) relê até 30 dias, e a PED tem 806 a
811 das ~816 horas do período. A série canônica (`canonical_rain_block_v`, ADR 0023) junta as duas fontes, então o
histórico do ponto se recompõe. O que não se recompõe é o **ao vivo**: durante a parada, o alerta e os olheiros do
rain_v2 ficam sem chuva.

## 4. Como fechar a causa (só leitura)

`scripts/onda21/extrair.sh`, no notebook, grava em `exports/onda21/`:

1. leituras `CEMADEN` e `CEMADEN_PED` desde 01/11 por estação: horas faltantes por estação, por hora do dia e por dia;
2. `ingestion_run` da fonte `CEMADEN`: intervalos sem run (pilha parada) contra as horas faltantes;
3. quarentena e `live_qc_drop` no período;
4. logs do `mapi-api` (erros, 429, timeouts do cliente `apac`), início do contêiner, `journalctl` de suspensão e
   `last -x` (desligamentos);
5. duas fotos do espelho, com 10 min de intervalo, contra as leituras do banco nas últimas 30 h (hipóteses b e d).

Regra de decisão, escrita antes de medir: hora faltante dentro de um intervalo sem run de mais de 24 h conta como (a);
hora faltante com leitura no espelho e ausente no banco conta como (b); hora ausente do espelho conta como (d).

## 5. Correção

Fica para depois da medida. Se (a) dominar, a correção é operacional (pilha fora do notebook ou religar ao voltar) e
cabe ao Lucas. Se (b) aparecer, a correção é trocar a marca por "leituras já entregues na janela" (conjunto por estação),
em branch, sem ir ao ar sem ok.

## 6. Acumulado ao vivo em modo sombra

`GET /api/admin/chuva-acumulada/ao-vivo?dryGapHours=6` (ADMIN). Para cada ponto, compõe as últimas 72 h + intervalo seco
com o QC ao vivo, fecha horas só com os 6 blocos de 10 min e chama `RainTableCalculator.currentEvent` (a mesma lógica da
tabela da fase 2). Hora faltante não vira zero: entra em `missingHourEnds`, e `acumuladoIncompleto` = em evento e com
hora faltante. Não grava nada e não muda o alerta. Teste: `LiveAccumulationServiceImplTest` (3 casos).
