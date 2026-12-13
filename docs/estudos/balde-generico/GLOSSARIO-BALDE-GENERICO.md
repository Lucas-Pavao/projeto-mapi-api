# Glossário do balde genérico (Fase 15)

Uma definição por termo, com a conta e o valor em Ibura. Termo que já está em `docs/sistema/GLOSSARIO.md` tem a mesma definição
aqui; este arquivo acrescenta a fórmula. Cotas "no MDT" estão no referencial do terreno do PE3D (voo de 2016). Cotas "NR"
estão na régua da maré da DHN: `NR = MDT + 0,821 m` (ADR 0009, emenda 1, RN 2603F).

## Termos

### Chuva do ponto

- **Definição** (ADR 0037, aprovado em 30/11/2026): a cada passo de 10 min, a chuva da **estação válida mais próxima** a até
  5 km que cobre o passo. Valem as checagens de mês reprovado, pico isolado e quarentena.
- Passo sem estação válida fica sem dado, nunca zero.
- O maior valor entre as estações (ADR 0022) e o IDW ficam só como sensibilidade.
- **Ibura:** estação 261160621A, a 0,70 km.


### Chuva forte

- **Fórmula:** soma móvel de 60 min (6 passos de 10 min) ≥ **25,15 mm** na série de chuva do ponto.
  - 25,15 = 0,5 × 50,3 mm/h, a chuva de 1 h com 1 ano de retorno (ADR 0017, regra `IDF`).
- **Dia com chuva forte:** dia de Recife com pelo menos um passo assim. O dia é o do fim do passo, então o passo que termina
  à meia-noite conta no dia novo (`criterio_fase13.dias_forte_por_ano`).
- **Por ano:** dias com chuva forte ÷ (passos com valor ÷ 144 ÷ 365,25).
- **Ibura:** **4,45 dias por ano** com a chuva do ponto (estação mais próxima, set/2021 a out/2026). Com o máximo entre
  estações eram 12,73.

### Saída afogada

- **Definição:** a maré (no MDT) passa da soleira da saída, isto é, do fundo do tubo onde a galeria do ponto despeja.
- **Fórmula** (regra B, carga): a galeria escoa uma fração `f = sqrt(clamp((rua − max(maré, soleira)) / (rua − soleira), 0, 1))`
  da capacidade. Saída afogada é `f < 1`.
- **Ibura:**
  - soleira −0,72 m no MDT, ou 0,10 m NR (PV 31398, tubo de 0,6 m; ADR 0009, emenda 3);
  - a maré passa disso **99,6% do tempo**;
  - a galeria escoa menos da metade (`f < 0,5`) em 33,6% do tempo.

### Saída fechada

- **Definição:** a maré chega à cota da rua. Não há mais desnível, e a galeria não escoa (`f = 0` na regra B).
- **Ibura:** maré ≥ 1,31 m no MDT (2,13 m NR) em **7,8% do tempo**. Este é o valor que vale.

### Profundidade da depressão

- **Fórmula:** `fill − MDT` no pixel do ponto, com `fill` o MDT preenchido (Priority-Flood exato do WhiteboxTools). É quanto a
  água sobe ali antes de escorrer para o lado.
- **Ibura:**
  - 0,218 m (fill 1,526 m, pixel 1,308 m; `terreno/onda16/ponto_terreno.csv`), e o máximo no raio de 5 m é 0,306 m;
  - pela curva cota-volume, até 15 cm acima da rua cabem **5,9 m³**.

### Cota da rua

- **Fórmula:** mediana do MDT de 1 m nos pixels válidos com centro a até 3 m do ponto (`terreno.py`, `cota_rua_m_raio3m`;
  emenda 3 da Fase 13).
- **Ibura:** **1,31 m no MDT = 2,13 m NR**. Fica 46 cm abaixo da maior maré de 2026 (2,59 m NR).

### Área contribuinte

- **Fórmula** (regra (c) da Fase 3, regra A da Fase 13): bacia D8 do pixel de maior acumulação a até 20 m do ponto. Só contam
  pixels a até 6 m do eixo de alguma via de veículo do OSM, com MDT de 1 m e WhiteboxTools 2.4.0
  (`docs/terreno/captacao/captacao.json`).
- **Ibura:**
  - **10.879 m²**;
  - a regra antiga, só com a via citada, dava 1.146 m²;
  - cada 1 mm de chuva traz `0,86 × 10.879 / 1000` = 9,4 m³.

### Dia de ALERTA

- **Definição:** dia de Recife com pelo menos um passo de 10 min em ALERTA. O passo está em ALERTA quando a lâmina projetada
  chega a **15 cm acima da rua** em algum instante das 6 h seguintes, no cenário central.
- **Por ano:** dias com ALERTA ÷ anos de passos calculados (`criterio_fase13.dias_por_ano`).

### Dia de ATENÇÃO

- **Definição:** dia de Recife com pelo menos um passo em ATENÇÃO **ou** em ALERTA, isto é, com nível máximo do dia ≥
  ATENÇÃO. A ATENÇÃO usa o cenário pessimista com o mesmo limiar de 15 cm.
- **Contagem:** é a contagem "ALERTA ou ATENÇÃO" das Fases 13 e 14 e a do portão (≤ 2 × dias com chuva forte). Dia só com
  ATENÇÃO sai por diferença.

### Dia com relato

- **Definição:** dia de Recife com pelo menos uma ocorrência de alagamento da Defesa Civil do Recife (CKAN, precisão de dia)
  a até **2 km** do ponto (`SimulacaoServiceImpl.RAIO_RELATO_M`).
  - O universo são 225 registros em 18 dias, de 13/05/2021 a 25/06/2024 (`PRE-REGISTRO-AVALIACAO.md`, seção 2.1).
- **Uso:** são dados de **calibração, nunca de validação** (regra 1 da onda 16).
- **Fora do conceito:**
  - a Central 156 não tem relato de alagamento;
  - os rótulos da validação de 2027 estão lacrados.
- **Ibura:** 13 dias no catálogo do ADR 0034.

## Contradições de Ibura, resolvidas

### Bocas de lobo

**Vale: 3 bocas (OBJECTID 3600, 3601 e 3602), com 0,084 a 0,335 m³/s.**

- **De onde vem a faixa:**
  - vertedor do HEC-22, `Q = 1,60·L·d^1,5` por boca, com lâmina d = 0,15 m;
  - o comprimento L vai de 0,6 a 1,5 m e o fator de entupimento de 0,5 a 0,8 (DAEE/CETESB);
  - 3 × 1,60 × 0,6 × 0,15^1,5 × 0,5 = 0,0837;
  - 3 × 1,60 × 1,5 × 0,15^1,5 × 0,8 = 0,3346.
- Sobre os 10.879 m², isso equivale a 32 a 129 mm/h.
- Fonte: `projeto-mapi-ai/data/capacidade/capacidade_efetiva.json`, Fase 4.1, `PRE-REGISTRO-CAPACIDADE-EFETIVA.md`.

"1 boca de 0,093 m³/s" (OBJECTID 3603; `docs/sistema/PARAMETROS-MODELO-FISICO.md` e a coluna antiga de `docs/sistema/ALINHAMENTO-PONTOS.md`)
é da **posição antiga** do ponto, antes do alinhamento de 21/11 (V39). Naquela posição, só uma boca ficava no alcance, e o
valor era o de L = 1,0 m sem fator. Fica como histórico.

### Depressão de Mascarenhas: 0,62 m ou 20 cm

**Vale: 0,197 m no ponto.** É a definição deste glossário (`fill − MDT` no pixel do ponto, no eixo da avenida). A água
transborda a 2,38 m, e a rua está a 2,183 m. Até 15 cm acima da rua cabem 113 m³.

"0,62 m" é a profundidade da **maior depressão a até 200 m** (9.243 m², fundo a 1,76 m, transbordo a 2,38 m, 1.775 m³),
medida no **fundo** dela, que fica a 2,9 m do eixo da avenida (`docs/arquivo/ONDA16-FASE3-PONTOS.md`, seção 2). Os dois números
estão certos, mas medem lugares diferentes.

### Saída fechada

**Vale: 7,8% do tempo (maré ≥ rua, 2,13 m NR).** É a regra de carga, que substituiu a regra linear na Fase 13.

| Número | O que mede | Limite (NR) | Fração do tempo, set/2021 a out/2026 |
|---|---|---|---|
| 99,6% | maré acima do fundo do tubo: **saída afogada** | 0,10 m | 99,6% |
| 81% | maré acima do topo do tubo (fundo + 0,6 m): "fechada" na **regra linear antiga** (ADR 0009, emenda 3) | 0,70 m | 81,3% |
| 7,8% | maré acima da rua: **saída fechada** na regra de carga atual | 2,13 m | 7,8% |

- Maré prevista da tábua da DHN, em passos de 10 min (`fatores_5anos.tide_10min`), sem o resíduo do tempo (±0,3 m).
- A regra linear tratava o tubo submerso como fechado. A regra de carga reconhece que, com a rua acima da maré, ainda há
  desnível para a água sair.
