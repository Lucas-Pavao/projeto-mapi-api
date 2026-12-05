# Ficha do lugar — descritores automáticos para qualquer coordenada (onda 19, etapa 1)

- Data: 2026-12-05 · Status: receita escrita **antes** de rodar a cidade e os pontos. Aprovação do desenho: ponto A ("faça
  todos").
- Código: `tools/terreno/ficha.py` (subcomandos `cidade` e `pontos`), rodado por `tools/terreno/run.sh ficha_cidade` e
  `run.sh ficha` (lista em `COORDENADAS=`). Testes: `tools/terreno/tests/test_ficha.py`.
- Regra 3 do prompt: **nenhum descritor feito à mão por ponto.** Exceção vira emenda desta receita e vale para todos.

## 1. Entradas

| Entrada | Arquivo | Fonte e licença |
|---|---|---|
| MDT 1 m (PE3D, 2016), com as folhas de Jaboatão | `terreno/com-jaboatao/mosaico.vrt` (hash no `.sha256`) | PE3D/SRHS, `docs/TERRENO-PE3D.md` |
| Bocas de lobo da cidade (15.889) | `docs/extratos/ficha-cidade/MI_c0_BL.geojson` | EMLURB/ESIG, `BASES_DRENAGEM_RECIFE_MI` camada 0, `TIPO='BL'`, baixado em 05/12/2026 (`MANIFESTO.csv`) |
| Vias de veículo do OSM no retângulo do MDT (42.052 vias) | `docs/extratos/ficha-cidade/vias_osm_mosaico.json.gz` | OpenStreetMap, ODbL, Overpass em 05/12/2026 |
| Canais (99) e rios (12) do Recife | `docs/extratos/esig-drenagem/cidade/MA_c2.geojson`, `MA_c3.geojson` | EMLURB/ESIG, 29/11/2026 |
| Bombas e comportas por canal | `docs/extratos/bombas-comportas.csv` | literatura 2011–2014 (`bombas-comportas.md`) |
| Preamar média no NR | 2,082 m (4.232 preamares, tábua DHN do Porto do Recife, 2021–2026) | `src/main/resources/tide/dhn-pe02-*.csv`; conta de 05/12/2026 |
| Δ NR ↔ MDT | +0,821 m | ADR 0009, emenda 1 |

## 2. Rasters da cidade (subcomando `cidade`, uma vez)

- O MDT reamostrado a **2 m** (média), como na Fase 14 (`generico.py`).
- WhiteboxTools v2.4.0, a mesma versão fixada no `run.sh`:
  - `FillDepressions` (exato) e `FillDepressions --fix_flats`;
  - `D8Pointer` e `D8FlowAccumulation` (células);
  - `ExtractStreams` com limiar de 2,0 km² (500.000 células; A_rede da Fase 14, ADR 0036);
  - `ElevationAboveStream` (HAND, para o mapa).
- `gdaldem slope` em porcentagem.
- Saída em `terreno/com-jaboatao/ficha/cidade/`, fora do git, com SHA-256 de cada raster no `cidade.meta.json`.

## 3. Descritores (subcomando `pontos`)

| Descritor | Definição (uma frase) | Unidade | Quando falta |
|---|---|---|---|
| `cota_rua_m` | mediana do MDT de 1 m no raio de 3 m (como `terreno.py atributos`) | m (datum do MDT) | `SEM_TERRENO` se não há pixel válido |
| `prof_depressao_m` | maior (preenchido − MDT) a 2 m no raio de 5 m | m | `SEM_TERRENO` |
| `area_ponto_m2` | área D8 que chega ao exutório da regra (c) da Fase 3: a célula de maior acumulação a ≤ 20 m do ponto, entre as que ficam a ≤ 6 m do eixo de uma via de veículo do OSM; sem via a 20 m, a de maior acumulação a ≤ 10 m (motivo `SNAP_10M_SEM_VIA`) | m² | `SEM_TERRENO` |
| `area_montante_50m_m2` | maior área D8 a ≤ 50 m do ponto (captação a montante, como a trava da Fase 3) | m² | `SEM_TERRENO` |
| `vol_15cm_m3` | volume abaixo de (cota da rua + 0,15 m) nas células da bacia do exutório, numa janela de 2 × 2 km | m³ | `SEM_TERRENO`; a coluna `bacia_toca_janela` avisa se a bacia passa da janela |
| `hand_m` | cota da rua menos a cota do MDT na primeira célula do caminho D8 com área ≥ 2,0 km² | m | `SEM_DRENAGEM_5KM` se o caminho passa de 5 km sem chegar |
| `dist_drenagem_m` | comprimento desse caminho D8 | m | idem |
| `dist_canal_m`, `canal_nome` | menor distância ao eixo de canal (ESIG MA_c2) ou rio (MA_c3), e o nome dele | m | `SEM_CANAL_1KM` acima de 1 km |
| `desnivel_canal_m` | cota da rua menos o menor valor do MDT de 1 m a ≤ 10 m do ponto do eixo mais próximo (leito ou água no dia do voo) | m | `SEM_CANAL_1KM` |
| `rua_menos_preamar_m` | cota da rua + 0,821 − 2,082 (preamar média no NR) | m | `SEM_TERRENO`. O viés MDT ↔ SGB (−0,37 m, ADR 0009) não é aplicado; entra como sensibilidade |
| `declividade_pct_50m` | média da declividade (2 m) no raio de 50 m | % | `SEM_TERRENO` |
| `bl_100m` | número de bocas de lobo do ESIG a ≤ 100 m | contagem | `SEM_CADASTRO_MI` se não há nenhuma a ≤ 500 m (por exemplo, Jaboatão, fora do ESIG do Recife) |
| `bomba_comporta` | `SIM` se o canal mais próximo, a ≤ 100 m, está na tabela de bombas e comportas; senão `SEM_INFORMACAO`, **nunca "não tem"** | categoria | — |

- Cada descritor tem uma coluna `<nome>_motivo`, vazia quando há valor.
- O `ficha.meta.json` grava os parâmetros acima e o SHA-256 de cada entrada.
- Duas execuções com as mesmas entradas dão o mesmo `ficha.csv` (teste de determinismo).

## 4. O que a ficha não faz

- Não usa nome de ponto, notícia nem rótulo.
- Não corrige nada por ponto.
- O cano do cadastro e a cota de fundo ficam de fora: estão vazios em mais de 90% da cidade (`RELATORIO-PREENCHIMENTO.md`).
