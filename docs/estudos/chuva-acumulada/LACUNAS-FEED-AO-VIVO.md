# Onda 21, fase 3 — lacunas do feed ao vivo do Cemaden

- Data: 2026-12-14. Branch: `onda21/dado-ao-vivo`.
- Pergunta: por que o feed ao vivo (`CEMADEN`, espelho da APAC) não tem leitura em cerca de 45% das horas desde 08/11/2026
  (fonte: `docs/estudos/fuso-chuva/RESULTADO-FUSO-CHUVA.md` §3)?
- Estado: **causa fechada com a medida no banco (14/12/2026, seção 7).** A api estava parada, com o notebook desligado
  ou suspenso, por mais tempo que a janela de ~24 h do espelho. Não há defeito de código. Nenhuma correção foi ao ar.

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
| a | Pilha parada (notebook desligado ou suspenso) por mais de ~24 h | **medida (seção 7): 99,2% das horas-estação perdidas; todas as 361 horas sem nenhuma estação** | **causa** |
| b | Leitura atrasada ou fora de ordem, pulada pela marca | no máximo 55 horas-estação (0,7%), com a api no ar | desprezível |
| c | Quarentena ou `live_qc_drop` | a perda é igual em 3 estações, o que não combina com QC por estação | baixo |
| d | O espelho não tem a leitura | a medir (duas fotos do espelho contra o banco) | a medir |
| e | Limite de requisições da APAC | 0 erros 429 em `ingestion_run`; as únicas 2 falhas da coleta `CEMADEN` foram "No space left on device" (15/11 e 30/11) | descartada |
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

**(a) domina** (seção 7), então a correção é operacional e cabe ao Lucas: a pilha fora do notebook, ou ligada durante a
quadra chuvosa. **(b) não aparece** em escala que justifique mudar a marca do coletor: são no máximo 55 horas-estação com
a api no ar. Não há correção de código.

## 6. Acumulado ao vivo em modo sombra

`GET /api/admin/chuva-acumulada/ao-vivo?dryGapHours=6` (ADMIN). Para cada ponto, compõe as últimas 72 h + intervalo seco
com o QC ao vivo, fecha horas só com os 6 blocos de 10 min e chama `RainTableCalculator.currentEvent` (a mesma lógica da
tabela da fase 2). Hora faltante não vira zero: entra em `missingHourEnds`, e `acumuladoIncompleto` = em evento e com
hora faltante. Não grava nada e não muda o alerta. Teste: `LiveAccumulationServiceImplTest` (3 casos).

## 7. Medida no banco (14/12/2026, notebook do Lucas)

**Como rodou:**

- `scripts/lacunas-feed/horas.sql` (só leitura) dá uma linha por hora e estação com leitura PED, de 08/11 a 14/12/2026.
  São 17.981 linhas, com 882 horas e 27 estações.
- Cada linha diz se há leitura ao vivo (`CEMADEN`) na mesma hora e se a api estava no ar. "No ar" = houve ciclo do alerta
  ou execução de coleta de qualquer fonte na hora.
- `scripts/lacunas-feed/analise.py` resume. A saída fica em `scripts/lacunas-feed/saida/` (`horas.csv.gz`, `resumo.json`,
  `SHA256SUMS`).

| Medida | Valor | Fonte |
|---|---|---|
| Horas com a api no ar | **23,8%** | `resumo.json`, `frac_horas_api_no_ar` |
| Horas-estação com leitura ao vivo, api no ar | **98,7%** (4.319 horas-estação) | `por_api_no_ar.True` |
| Horas-estação com leitura ao vivo, api parada | 45,5% (o que a janela de 24 h recuperou ao voltar) | `por_api_no_ar.False` |
| Horas com a api no ar e nenhuma estação ao vivo | 0 de 210 | `no_ar_horas_sem_nenhuma_estacao_viva` |
| Horas-estação sem leitura ao vivo | 7.503; destas, 7.444 (99,2%) em paradas de mais de 24 h, 55 com a api no ar e 4 em paradas curtas | `analise.py` sobre `horas.csv.gz` |
| Horas sem nenhuma estação ao vivo | 361 de 882, **todas** em paradas de mais de 24 h | idem |
| Atraso das horas recuperadas ao voltar (p50 / máximo) | 9,1 h / 24,0 h: a janela do espelho é de 24 h | `recuperadas_com_api_fora` |
| Erros 429, "too many" ou "rate" | 0 | `ingestion_run.error_summary`, fonte `CEMADEN` |
| Falhas da coleta `CEMADEN` | 2, ambas por disco cheio (15/11 21h e 30/11 13h UTC) | `ingestion_run`, `status <> 'OK'` |

**Paradas da api de mais de 24 h** (horas sem ciclo do alerta e sem coleta):

| Parada (UTC) | Horas |
|---|---:|
| 09/11 21h a 15/11 17h | 140 |
| 18/11 18h a 19/11 21h | 27 |
| 19/11 23h a 21/11 17h | 42 |
| 23/11 10h a 24/11 16h | 30 |
| 24/11 19h a 28/11 12h | 89 |
| 28/11 17h a 29/11 19h | 26 |
| 01/12 19h a 05/12 13h | 90 |
| 06/12 14h a 10/12 11h | 93 |
| 10/12 22h a 12/12 14h | 40 |
| **Total** | **577** |

**Conta de fechamento:** cada parada perde de vez o que passa de 24 h. A soma de (duração − 24 h) dá **361 h**, igual às
361 horas sem nenhuma estação ao vivo. As cerca de 130 h "sem causa registrada" da seção 3 eram paradas que o PROGRESSO
não anotou, como 09–15/11 e 06–10/12.

**Por recorte, com a api no ar:**

- **Por estação:** a pior tem 95,1% (260345402A e 261160618A); 12 das 27 têm 100%.
- **Por hora do dia:** a pior é 20h local, com 93,6%. Não há buraco fixo de horário.
- **Por dia:** as horas-estação sem leitura com a api no ar se concentram em 06/12 (14), 28/11 (12) e 19/11 (10). São
  estações isoladas.
- **Chuva ou seco:** 97,1% em hora de chuva (PED ≥ 0,2 mm) e 98,8% em hora seca.

**A PED preenche depois:** toda hora desta análise tem PED por construção. A série histórica não fica com buraco. Quem
perde é o alerta ao vivo durante a parada.

**Hipóteses b e d:** com a api no ar faltam no máximo 55 horas-estação (0,7%). As fotos do espelho do `extrair.sh` (item
5 da seção 4) ficam desnecessárias para decidir.

