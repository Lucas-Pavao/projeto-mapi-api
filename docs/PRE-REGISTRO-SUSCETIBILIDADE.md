# Pré-registro — suscetibilidade do lugar com muitos lugares (onda 19, etapa 3)

- Data: 2026-12-05 · Status: escrito **antes** de geocodificar os lugares e de calcular a ficha deles.
- Pedido: prompt da onda 19, etapa 3. Fontes autorizadas pelo Lucas em 05/12 ("use elas"): listas de pontos de alagamento da
  CTTU publicadas na imprensa e a lista de 2012 da EMLURB. A de 2012 não abriu (timeout); a "lista dos 159 pontos" não foi
  achada em fonte pública.

## 1. Lugares positivos (só o lugar; regra 2 do prompt)

- **Fontes lidas em 05/12/2026:**
  - Folha PE: 411354, 389586, 427315, 478900, 257133, 278280, 387360, 228461, 338646, 412657 e 389404;
  - Diario de Pernambuco: 11720289 e 3893644;
  - Portal de Prefeitura: 588860.
  - Texto citado e URL de cada item: `docs/extratos/lugares-alagamento/itens.csv`.
- **Entra:** item no Recife com logradouro mais (número, cruzamento ou referência nomeada).
- **Sai, pela regra:**
  - túnel e passagem "sob viaduto ou pontilhão": o MDT de terreno nu não representa a passagem;
  - via inteira sem referência ("Av. Gov. Agamenon Magalhães", "diversos trechos");
  - km de rodovia;
  - semáforo numerado;
  - Olinda e Paulista: fora do ESIG do Recife.
- **Coordenada:** no eixo da via citada (regra R1 da Fase 3).
  - Cruzamento: o ponto mais próximo entre as duas vias do OSM com aqueles nomes (incerteza 30 m).
  - Número: Nominatim (OSM) pelo número e projeção no eixo (60 m). Trecho "entre os números A e B": média das duas
    coordenadas (incerteza: metade da distância entre elas mais 60 m).
  - Referência nomeada: Nominatim pelo nome e projeção na via citada (150 m).
- **Junção:** itens a ≤ 150 m um do outro na mesma via viram um lugar.
- Nenhuma data, contagem ou intensidade vira valor de modelo.

## 2. Lugares de comparação

- Pontos sorteados ao longo das vias de veículo do OSM (`docs/extratos/ficha-cidade/vias_osm_mosaico.json.gz`), com
  probabilidade proporcional ao comprimento.
- Só onde há boca de lobo do ESIG a ≤ 500 m (cobertura do Recife) e MDT válido.
- **Estratos:** a mesma grade de 2 km dos blocos da seção 4. Em cada célula com lugar positivo, sorteiam-se 10 pontos por
  positivo; nas outras células da cobertura, 2 por célula. Semente 20261205.
- Fica de fora o sorteado a ≤ 200 m de um positivo.
- **Ressalva:** "não estar na lista" não prova que não alaga.

## 3. Regra de decisão sobre o tamanho (aprovada no ponto A)

- Com **≥ 60** lugares positivos únicos: logística (L2, C = 1) e EBM (`interactions=0`) com os descritores da seção 4, como
  no prompt.
- Com **< 60**: a etapa é **descritiva**. Mede-se o poder de separação de cada descritor sozinho, e o melhor vira a entrada
  "lugar" da etapa 4 (seção 5).

## 4. Descritores e medida

- **Só descritores do MDT,** que existem em qualquer coordenada, inclusive fora do Recife:
  - `prof_depressao_m`;
  - `hand_m`;
  - `rua_menos_preamar_m`;
  - `declividade_pct_50m`;
  - log10(`area_5m_m2` + 1);
  - log10(`area_montante_50m_m2` + 1).
- `bl_100m`, canal e bombas ficam de fora: dependem do ESIG do Recife.
- **Medida:** AUC de cada descritor (positivos contra comparação), no sentido que dá AUC ≥ 0,5, e esse sentido fica gravado.
  - IC95 por bootstrap de **blocos espaciais de 2 km** (1.000, semente 42).
  - Validação espacial: o sentido e a AUC são calculados deixando cada bloco de fora.

## 5. Saída para a etapa 4

- `suscetibilidade` = percentil do descritor vencedor (o de maior AUC fora do bloco) entre os pontos de comparação, de 0 a 1,
  no sentido gravado.
- Se nenhum descritor tiver IC95 da AUC todo acima de 0,5, a etapa 4 roda **sem** a parte do lugar, e isso é dito no
  relatório.

## 6. Saídas

`projeto-mapi-ai/reports/suscetibilidade/RELATORIO.md` e `suscetibilidade.json`; a lista em
`docs/extratos/lugares-alagamento/`.
