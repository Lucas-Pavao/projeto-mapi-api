# Apresentação ao orientador — 08/12/2026

Rascunho de 30/11/2026. Prints em `docs/apresentacao-0812/`. Os prints de tela logada são do front com dados **sintéticos**
(MSW): a tela é a mesma do ar, os números não são medição.

## 1. O que está no ar hoje

| Peça | O que faz | Estado | Fonte |
|---|---|---|---|
| Alerta por ponto (5 pontos críticos) | nível em 1, 3 e 6 h; só o administrador vê o nível | em sombra até a validação de 2027 | ADR 0035 e 0038; `PRE-REGISTRO-REGRA-SO-CHUVA-2027.md` |
| Chuva do ponto | estação válida mais próxima a até 5 km, a cada 10 min e por hora | no ar desde 30/11 17h12 UTC | ADR 0037; V50 e V51 |
| Previsão de chuva `rain_v1` | quantis em 1, 3 e 6 h; antecedência mediana de **20 min** para chuva forte, só com a chuva já caindo | no ar | `projeto-mapi-ai/reports/v4/rain/RELATORIO.md` |
| INMET | avisos e previsão do dia por município, com "visto às" | no ar | ADR 0029 |
| Tela por horizonte | bloco "Hoje": INMET, dia de risco (não validado), próxima hora do MAPi, sem combinar | no ar | ADR 0029 |
| Reprodução de eventos reais | o mapa revive um dia do catálogo | no ar | ADR 0034 |

![Mapa com o painel "Agora na RMR" e o card do ponto](apresentacao-0812/card-normal-apac-tela.png)

## 2. Normal da APAC no card

- **Fonte:** a climatologia da APAC (`dados.apac.pe.gov.br:41120/climatologia/`) só devolve imagens.
  - Os valores vêm por **microrregião**, sem postos.
  - A fonte não informa o período das normais nem traz termo de uso.
  - As 12 normais mensais foram transcritas à mão, com o SHA-256 de cada imagem. A soma anual da microrregião Recife é
    1.831,6 mm (`docs/extratos/apac-climatologia.md`).
- **No card:** "Chuva do mês até agora: X mm · normal do mês (APAC, microrregião Recife): Z mm", pela série da estação mais
  próxima. Dia sem nenhuma hora medida vira "sem dado". A linha não entra no alerta.
- **Em 30/11:** novembro teve de 0,2 a 6,6 mm nos 5 pontos, contra a normal de 29,1 mm. A APAC dá 3,8 mm para a
  microrregião no mesmo mês.
- **No ar** desde 30/11/2026, api `38951c4` e front `0ec8b32`.

![Card do ponto com a linha da APAC](apresentacao-0812/card-normal-apac.png)

## 3. Radar da APAC: a leitura da imagem não reproduz os pluviômetros

> A leitura da imagem do radar da APAC (legenda inferida e georreferência) não reproduz os pluviômetros.

- **O que foi feito:**
  - legenda de 15 classes, casada com a imagem por cor (inferida);
  - georreferência do painel;
  - comparação com os blocos de 10 min do Cemaden, de 12 a 30/11 (`projeto-mapi-ai/reports/radar/`).
- **Regra fixada antes de rodar:** o atraso (−3 a +3 h) e o deslocamento (±10 px) são escolhidos na primeira metade dos
  blocos e medidos uma vez na segunda. O critério é acerto ≥ 0,7.
- **Resultado:** acerto **0,06** na segunda metade (33 blocos). Com a posição do painel, 0,10.
- **Causas descartadas:**
  - **hora:** o melhor atraso é 0 min;
  - **arquivo:** a imagem gravada é a mesma do painel (6 de 6 SHA iguais);
  - **máscara:** ficou vazia;
  - **cinza 200,200,200:** só 4 de 72 blocos molhados caem nele.
- **O que se viu depois** (exploratório, não confirmatório):
  - Em 58 dos 72 blocos molhados, o pixel da estação está sem eco.
  - A até cerca de 2 km da estação há eco em **42 de 72** blocos molhados, contra 1 de 488 secos.
  - Nessa vizinhança, o volume do radar é 0,67 a 0,83 do medido. A legenda tem a ordem de grandeza certa; a leitura pixel a
    pixel é que falha.
- **Fica em aberto:** posição fina (1 a 3 km), célula pequena contra pluviômetro pontual, amostra de dois dias.
- **Por isso não houve GIF nem nowcast ao vivo** do radar.

![Estações do Cemaden sobre o CAPPI de 16/11 11h45: o eco forte está no mar](apresentacao-0812/estacoes_sobre_radar_202611161145.png)

![Imagem gravada sobre os bairros do Recife: eco de solo em terra, pancadas no mar](apresentacao-0812/gravado_x_painel_202611301025.png)

## 4. Nowcast ao vivo em sombra

Não rodou. O bloco C dependia de a leitura do radar passar na conferência.

## 5. Horizontes

| Horizonte | Fonte | Estado |
|---|---|---|
| Dia | INMET (aviso e previsão) | no ar, oficial |
| Dia | Climatologia da APAC (normal do mês) | no ar, contexto, fora do alerta |
| Dia | Dia de risco do MAPi | não validado |
| 30 a 120 min | Radar da APAC (extrapolação) | planejado; a leitura não passou na conferência |
| 1, 3 e 6 h | `rain_v1` (rede + Open-Meteo) | no ar; `rain_v3` em sombra a partir do implante da IA nova |
| 0 a 20 min | Pluviômetros (chuva do ponto, alerta) | no ar, em sombra até 2027 |

## 6. Resultados negativos já medidos

- **Balde genérico** (ADR 0036): Peirce somado 0,000 nos 5 pontos, contra 0,169 do alerta de hoje e 0,292 da regra "chuva forte
  no dia". Não adotado.
- **Satélite GOES RRQPE** (`projeto-mapi-ai/reports/v4/rain_v2/RELATORIO.md`): ganho de 1,3% no erro de quantil em 1 h, e 0 de
  28 eventos avisados antes de chover (mínimo pré-registrado: 3). Além disso, o produto foi aposentado pela NOAA em 02/11/2026.
- **Modelo numérico (Open-Meteo) sozinho** (`reports/v4/rain/RELATORIO.md`): não vence a climatologia em 1 h nem em 6 h no
  teste. Só ajuda somado à rede.
- **`rain_v3`** (estação mais próxima, `reports/rain_v3/RELATORIO.md`): 4 de 13 eventos avisados e antecedência mediana de 0 min
  (0 a 10), contra 19 de 28 e 20 min do `rain_v1`.
- **Radar da APAC lido pela imagem** (seção 3): acerto 0,06 contra o critério de 0,7.

## 7. Depois de 08/12

- Pedido 10 à APAC (`docs/pedidos/10-apac-duas-unas-limiares-e-fuso.md`, item 4; ainda não enviado):
  - legenda oficial em mm/h ou dBZ;
  - geometria da imagem;
  - termo de uso;
  - histórico do CAPPI.
- Radar completo no pré-registro de 2027, se a leitura passar (`PROMPT-NOWCAST-RADAR.md`).
- Bloco C do dado genérico: a emenda do pré-registro (api #92) espera o orientador.
- Implante da IA nova (sem TensorFlow, ia #30): espera o dump ir para o Drive e a autorização do build.
