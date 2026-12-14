# Pré-registro — regra só de chuva como candidata a alerta principal na validação de 2027 (onda 16, Fase 15)

- Data: 2026-11-30 · Status: **proposta**. Os números marcados com [fechar] são fechados pelo Lucas com o orientador antes do
  congelamento de 2027 (`docs/estudos/validacao-2027/CONGELAMENTO-2027.md`), junto com os de `docs/estudos/validacao-2027/PRE-REGISTRO-VALIDACAO-2027.md`.
- Decisão de origem: o Lucas escolheu, em 30/11, a "opção 1": registrar a regra só de chuva como candidata e manter o balde
  como explicação do "por quê" (ADR 0038).
- Complementa o `PRE-REGISTRO-VALIDACAO-2027.md`: o período, os eventos, as fontes de rótulo, as métricas, as exclusões e os
  buracos são os de lá. Este documento só acrescenta as candidatas e a regra de decisão entre elas e o alerta único.

## 1. Por que esta candidata (declaração de contaminação)

- **O que motivou a escolha** foi a etapa 2 da Fase 14 (`projeto-mapi-ai/reports/generico/etapa2.json`).
  - Nos dias do catálogo do ADR 0034, a regra "chuva forte no ponto no dia" teve o maior Peirce somado: **0,292**
    [0,026; 0,553], contra 0,169 [0,021; 0,332] do alerta de hoje e 0,000 do balde genérico.
  - Por ponto, Mascarenhas teve 0,329 contra 0,197, e Ibura 0,442 contra 0,000.
- **Por que esses números não valem como prova:**
  - são dias de calibração (Defesa Civil, 2021–2024), já olhados antes (regra 1 da onda 16);
  - a medida foi por dia, não por evento com hora;
  - a série de chuva era a do máximo entre estações.
- **O que o balde mostrou:** nas Fases 14 e 15 ele não ficou plausível com dado aberto. Em Ibura e em Mascarenhas, os dias de
  ALERTA por ano ficaram acima dos dias de chuva forte em toda a faixa de capacidade do cadastro
  (`projeto-mapi-ai/reports/fase15/`).
- **O que nada aqui usa:** rótulo de 2027 ou o armazenamento lacrado.

## 2. As candidatas

### R60, candidata principal: chuva medida forte no ponto

- **Regra:** um passo de 10 min com fim em t fica em **ALERTA** se a chuva medida no ponto em (t − 60 min, t] somar
  **≥ 25,15 mm**. É a chuva forte do ADR 0017: 0,5 × 50,3 mm/h, a chuva de 1 h com 1 ano de retorno.
- **Série:** chuva do ponto pelo método **`MAIS_PROXIMA`**, a estação válida mais próxima a até 5 km que cobre o passo
  (`PointRain10MinComposer`, ADR 0037). As checagens são as de sempre: mês reprovado, pico isolado e quarentena.
- **Sem dado:** se algum dos 6 passos da janela não tiver valor, o passo fica `SEM_DADO`. Ele nunca conta como "sem alerta"
  e é contado à parte, como no pré-registro da validação (seção 7).
- **Episódio:** passos em ALERTA separados por menos de 3 h são o mesmo episódio, como na seção 2 da validação.
- **Quando se calcula:** depois do fim do período, a partir das leituras guardadas no banco. Usa a exportação
  `GET /api/alerta/serie-10min.csv?metodo=MAIS_PROXIMA` com o código da tag congelada. Nada muda no ar para isso.
- **Vale para qualquer ponto** com estação a até 5 km, incluindo Derby e Jaboatão.

### R-prev, candidata com antecedência: chuva forte prevista

- **Regra:** `rain_alert` em `ATENCAO` ou `ALERTA` no ciclo, isto é, P(chuva forte em 1 h) do `rain_v1` ≥ L_liga = 0,1055 ou o
  `ALERTA` medido de 10 min (ADR 0026). `SEM_DADO` fica à parte.
- Já é gravada em cada ciclo, em `alert_point_cycle.rain_alert`. Não precisa de código novo.
- **Serve para medir a antecedência.** Não decide a adoção (seção 3).

## 3. Regra de decisão (escrita antes)

1. A R60 e o alerta único (ALERTA) são medidos com os mesmos eventos, a mesma janela de acerto (início − 6 h a início + 2 h) e
   as mesmas métricas da seção 4 da validação.
2. **A R60 vira o alerta principal se as duas condições valerem juntas:**
   - cumpre o critério de sucesso da seção 6 da validação: POD ≥ 0,7 com FAR ≤ 0,5 no total dos pontos [fechar];
   - o CSI dela não fica abaixo do CSI do alerta único. Em números: o IC 95% da diferença (CSI do alerta único − CSI da R60),
     por bootstrap pareado de eventos (B = 2000, semente 20270315), contém 0 ou fica abaixo de 0 [fechar].
3. **Empate fica com a R60.** Com o mesmo desempenho, vale a regra mais simples, que funciona em qualquer ponto sem cadastro.
4. Se só o alerta único cumprir a seção 6, ele continua. Se nenhum dos dois cumprir, o resultado é "nenhum adotado" e fica
   registrado como inconclusivo, nunca como sucesso.
5. Com menos de 10 eventos observados no total, o resultado é "inconclusivo", como na validação.

## 4. Relatado, sem decidir

- **R-prev:** POD, FAR, CSI e antecedência mediana, com IC por bootstrap de evento.
- **R60 com as outras séries:** `MAXIMO` (o padrão de hoje, ADR 0022) e `IDW`.
- **R60 com outros limiares:** 20,9 mm em 10 min (o `ALERTA` medido do ADR 0026) e 25 mm em 6 h (linha de base 2 da
  validação).
- **R60 por ponto**, com IC de Clopper–Pearson.

## 5. O que fica como está

- Nada no ar muda. O alerta único segue em modo sombra, e a chuva do ponto no ciclo segue `MAXIMO` até o Lucas decidir
  (ADR 0037).
- O balde fica como explicação na tela (fatores e "por quê").
- Mudança neste documento depois do congelamento só entra como emenda datada, nunca depois de abrir os rótulos.

## Emenda 1 (30/11/2026, antes do congelamento): séries, R-prev e motivação refeita

Decisões do Lucas de 30/11/2026. Nenhum rótulo de 2027 foi lido. A regra de decisão da seção 3 **não muda**.

### 1. Série de chuva de cada candidata e do alerta único

| Quem | Série | Desde |
|---|---|---|
| R60 | chuva do ponto em 10 min pela estação válida mais próxima (`MAIS_PROXIMA`, ADR 0037) | já era a da seção 2 |
| Alerta único (estado do balde e chuva medida do ciclo) | `MAIS_PROXIMA` (`mapi.alerta.rain.metodo-chuva-ponto`) | 30/11/2026 17h12:38 UTC, o primeiro ciclo com `alert_point_cycle.rain_method = MAIS_PROXIMA` |
| Linhas de base "chuva medida em 6 h ≥ 25 mm" e persistência (`PRE-REGISTRO-VALIDACAO-2027.md`, seção 5) | `MAIS_PROXIMA` | nesta emenda |
| Controles negativos (ponto-dia com 15 a 40 mm medidos e sem ocorrência a 500 m; validação, seção 3) | `MAIS_PROXIMA` | nesta emenda |

- **`MAXIMO`** (ADR 0022) fica só como sensibilidade relatada na seção 4.
- **Projeção do alerta único:** continua sendo a chuva prevista do `rain_v1`, que tem alvo `MAXIMO`
  (`docs/extratos/limiares-por-serie.md`, item 3).
- **Efeito da troca, declarado em números** (séries de set/2021 a out/2026, `docs/extratos/limiares-por-serie.md`):
  - **Controles negativos:** dias por ano com 15 a 40 mm no ponto caem de 47–57 (máximo) para 25–34 (mais próxima), cerca de
    metade. O intervalo da especificidade fica mais largo.
  - **Linha de base "6 h ≥ 25 mm":** dias por ano caem de 33–52 para 14–20.
  - **Chuva forte (60 min ≥ 25,15 mm):** dias por ano caem de 9,5–16,9 para 3,2–4,6.
  - **Mínimo de 10 eventos** (validação, seção 6): conta eventos de **alagamento observado**, não de chuva, então a série não
    o muda. A R60 liga em menos dias, por isso o risco de "inconclusivo" fica do lado do POD da R60, não do número de eventos.

### 2. R-prev

- **Modelo:** a R-prev é o `rain_alert` já gravado em cada ciclo, alimentado pelo **`rain_v1`**, com alvo `MAXIMO` (o maior
  acumulado entre as estações a até 5 km) e `L_liga` = 0,1055. Ela mede um evento mais frequente que o da R60.
- **Sensibilidade relatada, sem decidir:** o `rain_v3`, com a mesma série da R60 (`projeto-mapi-ai/reports/rain_v3/RELATORIO.md`;
  em sombra na tabela `rain_forecast_shadow`).
  - No teste da simulação do dado como chega, de 2025 em diante, tem 13 eventos de chuva forte, 4 avisados e antecedência
    mediana de 0 min (IC 0 a 10). O `rain_v1` tem 28 eventos, 19 avisados e 20 min (IC 5 a 40).
  - Com menos de 15 eventos, os IC são largos.
- **Achado:** com a série da R60, a previsão por pluviômetro quase não dá antecedência. Nenhum dos dois modelos avisou antes de
  começar a chover no ponto. Antecedência real depende de ver a chuva chegando do mar: radar e satélite (ADR 0033).

### 3. A motivação (seção 1), refeita com a série nova

Mesmos 400 pontos-dia da etapa 2 da Fase 14 (40 com relato, 360 sem relato; `projeto-mapi-ai/reports/generico/etapa2.json`),
regra "chuva forte no ponto no dia de Recife", IC por bootstrap de dia (B = 2000, semente 20261130):

| Série | POD | POFD | Peirce (IC 95%) |
|---|---|---|---|
| `MAXIMO`, série de 17/11 (a da motivação) | 20/40 = 0,500 | 75/360 = 0,208 | **0,292** (0,026 a 0,553) |
| `MAXIMO`, posição atual dos pontos | 21/40 = 0,525 | 64/358 = 0,179 | 0,346 (0,080 a 0,624) |
| **`MAIS_PROXIMA`** (a da R60) | 9/40 = 0,225 | 9/358 = 0,025 | **0,200** (0,069 a 0,356) |

- **Nenhum desses números é prova.** São dias de calibração da Defesa Civil (2021–2024), já olhados antes (regra 1 da onda 16).
- **Com a estação mais próxima,** a regra quase não dá alarme falso (9 em 358), mas acerta 9 de 40 dias com relato. O Peirce
  fica abaixo do 0,292 da motivação, com IC que se sobrepõe ao do alerta de hoje (0,169; 0,021 a 0,332).

### 4. O que não muda

A regra de decisão da seção 3, os números marcados [fechar], o período e as fontes de rótulo.

## Emenda 2 (14/12/2026, aprovada): candidata R-ACUM, acumulado do evento

**Status: aprovada pelo Lucas em 14/12/2026 (merge do PR #124).** X e k seguem [fechar] até a conversa com o Prof. Paulo e
fecham antes do congelamento de 15/03/2027.
Decisões do Lucas de 14/12/2026 já escritas abaixo: intervalo seco de 6 h, regra de decisão "R60 ou R-ACUM" e medida
pelo pipeline da ia, com a tag `validacao-2027-congelada`. X e k são proposta e dependem do Prof. Paulo [fechar].
Nenhum rótulo de 2027 foi lido. ADR: `docs/adr/0051-regra-de-acumulado-do-evento-r-acum.md` (proposto). Onda 21, fase 4.

### 1. Por que (declaração de contaminação)

- Nos 5 dias de alagamento verificados de Ibura (25/05/2022, 28/05/2022, 06/02/2025, 15/05/2025, 24/04/2026), a R60
  móvel liga em 2, e a regra "acumulado do evento ≥ 40 mm" liga nos 5 (fonte: ia
  `analysis/chuva-acumulada/saida/regras_gap3.csv` e `regras_gap6.csv`).
- **Esses 5 dias são conferência circular.** Foram eles que motivaram a candidata, e o limiar de 80 mm da referência do
  Lucas saiu deles. Nada nesta emenda escolhe X, k ou o intervalo seco por eles.

### 2. A regra

- **Evento de chuva:** horas cheias com chuva ≥ 0,2 mm no ponto, separadas por menos de **G = 6 h** sem chuva.
  - Decisão do Lucas, 14/12/2026, com justificativa física no ADR 0051.
  - 3 h e 12 h são relatadas como sensibilidade, sem decidir.
  - É o `RainEventDetector` com `dryGapHours = 6` (rota `GET /api/analise/eventos-chuva/tabela`, PR api #122).
- **R-ACUM:** um passo de 10 min com fim em t fica em **ALERTA** se o acumulado do evento em curso até t for ≥ X mm.
  Acumulado = horas cheias do evento já fechadas + passos de 10 min da hora corrente até t.
- **Série:** a mesma da R60 (`MAIS_PROXIMA`, ADR 0037), com as mesmas checagens.
- **Sem dado:** hora faltante nunca vira zero. Se o evento tem hora faltante até t:
  - a soma das horas válidas já passa de X: **ALERTA** (é um limite inferior);
  - não passa: **SEM_DADO**, contado à parte, como na R60.
- **Episódio:** fica ligada do passo que passa X até o fim do evento; episódios separados por menos de 3 h são o mesmo
  (validação, seção 2).
- **Quando se calcula:** depois do período, pelo **pipeline da ia** (`projeto-mapi-ai/analysis/chuva-acumulada/`, série
  `MAIS_PROXIMA` com o QC da onda 20). Decisão do Lucas, 14/12/2026.
  - Com o código da tag congelada `validacao-2027-congelada`, a mesma da R60 (`docs/estudos/validacao-2027/CONGELAMENTO-2027.md`).
  - O QC da onda 20 **não** é portado para o Java.
  - Ao vivo, só em modo sombra (`GET /api/admin/chuva-acumulada/ao-vivo`, PR api #123).
- **Duas séries, declaradas antes:** a tela ao vivo e a rota da tabela usam a série da api, **sem** o QC da onda 20. A
  regra oficial usa a série da ia, **com** o QC. A diferença medida na conciliação de Ibura, de 01/09/2021 a 16/11/2026,
  com intervalo seco de 3 h (`docs/estudos/chuva-acumulada/CONCILIACAO-TABELA.md`, seção 2, PR #122):

| Número | ia, com QC (oficial) | api, sem QC (tela) | Diferença |
|---|---:|---:|---:|
| Horas válidas | 43.738 | 43.807 | +0,2% |
| Eventos de 40 mm por ano | 11,62 | 11,41 | −1,9% |
| R60 em janela móvel, dias por ano | 4,41 | 4,40 | −0,2% |
| Evento de 24/04/2026, total | 94,8 mm | 89,0 mm | −6,1% |

  - Das 78 grandezas conciliadas, 7 diferem mais de 5%. Nenhuma diferença vem do código da rota: todas vêm do QC ou de
    contagem pequena.
  - Por isso, em 2027, um acumulado mostrado na tela pode diferir do que a regra oficial mede depois. Vale o número da
    ia. A diferença por evento é relatada, sem trocar o resultado.

### 3. Como X é fixado: pela frequência, sem rótulo

1. **N_rel** = dias por ano com relato de alagamento perto de Ibura na fonte de rótulo, contados só como número por ano,
   antes do congelamento, sem cruzar com a chuva de cada dia.
   - **Proposta do Lucas (14/12/2026), [fechar] com o Prof. Paulo:** CKAN da Defesa Civil a até **2 km** do ponto.
     São 13 dias em 13/05/2021 a 25/06/2024 (3,12 anos), ou **N_rel = 4,2 por ano**
     (`docs/estudos/chuva-acumulada/frequencia-base.sql`).
   - A até 500 m o CKAN tem **0 dias**, e o Recife todo (18 dias, 5,8 por ano) superestima a frequência num ponto só.
   - O efeito dos 0 dias a 500 m no critério de acerto da validação é uma pergunta à parte (`PERGUNTAS-LUCAS.md`, item 7).
2. **Frequência-alvo** = k × N_rel dias por ano. **Proposta: k = 2** [fechar], o que dá 8,3 dias por ano. k > 1 aceita
   alarme falso em troca de POD.
3. **X** = o menor valor da grade de 5 em 5 mm cujos dias por ano com a R-ACUM ligada ficam ≤ k × N_rel, pela curva da
   série de 01/09/2021 até o último dado (`analysis/chuva-acumulada/saida/curva_x.csv`, sha256 `1d5ff955…2661`).

**X proposto: 90 mm** [fechar]. Com G = 6 h, a R-ACUM liga 8,2 dias por ano com X = 90 mm, o primeiro valor ≤ 8,3.
Com X = 85 mm seriam 8,8 dias por ano.

Curva "dias por ano × X" com G = 6 h, sem rótulo (fonte: `curva_x.csv`, sha256 `1d5ff955…`):

| X (mm) | 40 | 50 | 60 | 70 | 80 | 85 | **90** | 95 | 100 | 120 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Dias por ano | 22,0 | 16,4 | 13,2 | 11,0 | 9,6 | 8,8 | **8,2** | 7,6 | 6,6 | 5,0 |

Sensibilidade do X a N_rel e k, com G = 6 h:

| N_rel | k = 2 | k = 3 |
|---|---:|---:|
| 2 km, 4,2 por ano | **90 mm** | 65 mm |
| Recife todo, 5,8 por ano | 70 mm | 50 mm |

Ordem de grandeza, só para ler a tabela: o catálogo do ADR 0034 tem 12 dias com relato em Ibura em ~4,7 anos (2,6 por
ano; `projeto-mapi-ai/reports/generico/etapa2.json`). Ele **não** é fonte da seção 3 e não fixa N_rel.

### 4. Janela de acerto e controles negativos

- **Janela:** a mesma da validação, (início − 6 h, início + 2 h). A R-ACUM só liga depois de X mm, então um alagamento
  que começa mais de 2 h antes de o acumulado passar X é perdido por construção. Relatar à parte quantos eventos foram
  perdidos assim (o acumulado passou X depois de início + 2 h).
- **Conferência circular, só para ver o atraso:** nos 5 dias, com G = 6 h, o acumulado passou 40 mm entre 13h UTC da
  véspera e 00h UTC do dia (`janela_x_dias_alagamento.csv`). A hora de início do alagamento não é conhecida nesses dias.
- **Controles negativos** (validação, seção 3): ponto-dia com 15 a 40 mm e nenhum relato a 500 m. Na série de 5 anos,
  com as 24 horas válidas, são 133 dias (26,7 por ano). A R-ACUM liga em parte deles porque o evento cruza a meia-noite
  (fonte: `controles_negativos.csv`, G = 6 h):

| Regra | Dias de controle em que liga |
|---|---:|
| R60 móvel | 3 de 133 (2,3%) |
| R-ACUM, X = 40 | 26 (19,5%) |
| R-ACUM, X = 60 | 15 (11,3%) |
| R-ACUM, X = 80 | 11 (8,3%) |
| R-ACUM, X = 90 (proposto) | 7 (5,3%) |

- Relatar a especificidade nos controles (1 − fração) com IC de Clopper–Pearson, para a R60 e a R-ACUM.

### 5. Regra de decisão: "R60 ou R-ACUM" como candidata única (decisão do Lucas, 14/12/2026)

- **Candidata:** "R60 ou R-ACUM". Um passo fica em ALERTA se a R60 (seção 2) ou a R-ACUM ligar.
  - Ela entra no lugar da R60 na regra de decisão da seção 3 deste documento, que não muda: os mesmos eventos, a mesma
    janela, as mesmas métricas e o mesmo bootstrap (B = 2000, semente 20270315).
  - Empate com o alerta único fica com a candidata.
  - É uma comparação só, sem correção para comparações múltiplas.
- **Relatado como descrição, sem decidir:** acertos e falsos alarmes de cada parte, com IC:
  - eventos acertados só pela R60, só pela R-ACUM e pelas duas;
  - episódios de falso alarme de cada parte;
  - a R60 sozinha e a R-ACUM sozinha nas métricas da seção 4 da validação.
- **No histórico, com G = 6 h e X = 90 mm, sem rótulo de 2027** (ia `analysis/chuva-acumulada/saida/d1_partes.csv`,
  sha256 `263ee892…`):

| Parte | Dias por ano | Controles negativos em que liga |
|---|---:|---:|
| Só a R60 móvel | 2,6 | 2,3% |
| Só a R-ACUM | 6,4 | 5,3% |
| As duas | 1,8 | 0% |
| **R60 ou R-ACUM** | **10,8** | **7,5%** |

- **Conferência circular**, dia D ou véspera:
  - a R60 liga em 2 dos 5 dias (28/05/2022 e 24/04/2026);
  - a R-ACUM com X = 90 liga em 4 dos 5, todos menos 15/05/2025;
  - a união liga em 4 de 5. Com X = 80 seriam 5 de 5.
  - Isso não escolhe X: o X sai da frequência (seção 3).

### 6. O que não muda

A R60, a R-prev, a regra de decisão da seção 3 contra o alerta único, o período, as fontes de rótulo e os [fechar] já
existentes. Nada muda no ar.
