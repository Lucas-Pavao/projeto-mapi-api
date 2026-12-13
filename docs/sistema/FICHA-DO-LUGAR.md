# Ficha do lugar — descritores automáticos para qualquer coordenada (onda 19, etapa 1)

- Data: 2026-12-05 · Status: receita escrita **antes** de rodar a cidade e os pontos. Aprovação do desenho: ponto A ("faça
  todos").
- Código: `tools/terreno/ficha.py` (subcomandos `cidade` e `pontos`), rodado por `tools/terreno/run.sh ficha_cidade` e
  `run.sh ficha` (lista em `COORDENADAS=`). Testes: `tools/terreno/tests/test_ficha.py`.
- Regra 3 do prompt: **nenhum descritor feito à mão por ponto.** Exceção vira emenda desta receita e vale para todos.

## 1. Entradas

| Entrada | Arquivo | Fonte e licença |
|---|---|---|
| MDT 1 m (PE3D, 2016), com as folhas de Jaboatão | `terreno/com-jaboatao/mosaico.vrt` (hash no `.sha256`) | PE3D/SRHS, `docs/sistema/TERRENO-PE3D.md` |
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

## 5. Emendas feitas depois de olhar Ibura (piloto), valendo para todos

- **Emenda 1:** o exutório da regra (c) não pode cair a ≤ 3 m do eixo de canal ou rio do ESIG. Fora da cobertura do ESIG do
  Recife, o canal sai como `SEM_CADASTRO_MA`, e não como `SEM_CANAL_1KM`. Em Ibura, isso não mudou nada: o canal fica a 32 m
  das células em questão.
- **Emenda 2 (trava da área da Fase 3):**
  - grava-se também `area_5m_m2` (exutório a ≤ 5 m);
  - se A(20 m) / A(5 m) > 10, `area_ponto_m2_motivo = TRAVA_AREA`;
  - o mesmo limite de 10 de `tools/terreno/trava_area.py`.
- Saída depois das emendas: `docs/terreno/ficha/ficha.csv` (SHA-256 `32b88aa0…`). Duas execuções dão o mesmo arquivo.

## 6. Os 5 pontos (05/12/2026), lado a lado com o que já se sabia

| Ponto | Ficha automática | O que já se sabia | Confere? |
|---|---|---|---|
| Ibura | rua 1,31 m; depressão 0,28 m; área 781 mil m² (**TRAVA**), 10,9 mil m² a 5 m; HAND 0,78 m; canal Cabeceira do Aeroporto a 13,4 m; rua 0,05 m acima da preamar média; 8 bocas de lobo a 100 m; bomba SIM | rua 1,31 m; canal a 13 m, rua 5 cm abaixo da margem (`CANAIS-LEVANTAMENTO.md`); regra (c) a 1 m = 10.879 m², trava 111 (`area_regras.csv`); soleira genérica 0,529 m → HAND 0,78 m (`generico.json`); 3 bombas (literatura) | sim, com a trava |
| Mascarenhas | rua 2,18 m; depressão 0,28 m; área 30,4 mil m²; 100 m³ até 15 cm; HAND 0,72 m; canal da Malária a 497 m | depressão 0,197 m no pixel e 0,28 m a 5 m (`ONDA16-FASE3-PONTOS.md`); 40.159 m² e 113 m³ (`fase15/checagem_mascarenhas.md`); canal a 496 m | sim |
| Derby | rua 2,43 m; sem depressão (0,003 m); área 4,8 mil m² (**TRAVA**, 28 m² a 5 m); canal Derby–Tacaruna a 24 m; bomba e comporta SIM | depressão 0; trava 415 (`ALINHAMENTO-PONTOS.md`); canal a 23,9 m; comportas e 6 bombas (literatura) | sim |
| CIn | rua 7,68 m; área 85,6 mil m²; HAND 3,77 m; canal do Cavouco a 231 m; 0 bocas de lobo a 100 m | regra (c) 82.483 m²; boca de lobo mais próxima a 105 m (`area_regras.csv`); canal a 231 m | sim |
| Jaboatão | rua 41,6 m; HAND 4,59 m; drenagem a 254 m; `SEM_CADASTRO_MI` e `SEM_CADASTRO_MA` | fora do ESIG do Recife; ponto em revisão pela posição | sim (sem cadastro) |

## 7. Discordâncias em Ibura e o que virou cada uma

1. **Área 781 mil m² contra 10,9 mil m² a 1 m:**
   - as células de maior acumulação a ≤ 20 m são da pista oposta da Av. Recife, 19 cm mais baixa, a 19 m do ponto, onde corre
     o escoamento de uma bacia de 0,78 km²;
   - na grade de 2 m, o raio de 20 m alcança essa pista; na de 1 m, não alcançava;
   - **virou a emenda 2 (trava)** e a limitação abaixo. Os modelos das etapas 3 e 4 não usam `area_ponto_m2` quando travada;
     usam `area_5m_m2` e `area_montante_50m_m2`.
2. **Volume até 15 cm de 5.890 m³ contra os 5,9 m³ da Fase 14:**
   - é a mesma causa: a bacia do exutório travado inclui a pista oposta;
   - **limitação declarada.** `vol_15cm_m3` só vale onde a área não está travada.
3. **Desnível até o canal de 0,21 m contra 0,40 m (rua − leito, `canais_pontos.csv`):**
   - o leito aqui é o menor valor do MDT a ≤ 10 m do ponto projetado no eixo do MA_c2; lá era a menor cota a meia largura do
     eixo do trecho;
   - o canal é coberto em parte, e o MDT vê a laje;
   - **limitação declarada.**
4. **Bombas:** a ficha marca SIM pelo nome do canal. A posição exata da estação na avenida não tem fonte (pedidos 06 e 12).
   **Limitação.**
5. **Bolsão e maré:**
   - a rua fica 0,05 m acima da preamar média (2,082 m NR), o que é coerente com "a maré sozinha alaga a Av. Recife" (EMLURB,
     citada no relatório de 05/12);
   - com o viés de −0,37 m do ADR 0009, ficaria abaixo;
   - **limitação** (datum).

## 8. Conferência na rua

Campos novos da ficha de campo: `docs/campo/FICHA-BOCAS-DE-LOBO.md`, seção 6.
