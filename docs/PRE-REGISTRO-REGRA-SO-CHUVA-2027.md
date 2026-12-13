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
