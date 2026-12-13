# Balde genérico, etapas 1 (Ibura) e 2 (transferência): plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** rodar fora do ar o balde com dados comuns: ajustar o único parâmetro global (i_eq) em Ibura e testá-lo, sem
ajuste, nos outros 4 pontos contra o modelo de hoje e a regra só de chuva.

**Architecture:** a api ganha uma etapa de terreno (`tools/terreno/generico.py`, container GDAL fixado) que acha, só pelo
MDT, a drenagem a jusante de cada coordenada e grava `docs/terreno/generico/generico.json`. A IA copia esse JSON para
`data/generico/` e ganha `mapi_ai/flood/generico.py` (parâmetros e passo do balde) e `mapi_ai/flood/avaliacao_generico.py`
(Peirce, bootstrap, escolha do i_eq e as duas etapas). Ambos usam o motor da Fase 13 (`criterio_fase13.Ponto`, `estado`,
`projeta`). Nada muda no que vai ao ar.

**Tech Stack:** Python 3.12, numpy, pandas e pytest na IA; GDAL 3.10 por digest, numpy e WhiteboxTools 2.4.0 no container
do terreno.

**Spec:** `docs/estudos/balde-generico/2026-11-30-balde-generico-design.md` (aprovado pelo Lucas em 30/11: "aprovado, pode seguir
com o plano começando por Ibura").

## Global Constraints

- Nada no ar muda: nenhum arquivo em `projeto-mapi-api/src/`, `projeto-mapi-ai/mapi_ai/flood/forecast.py` ou no front.
- Núcleo só com chuva, maré e MDT. Sem bomba, comporta, cano do cadastro, bocas de lobo ou 156.
- Motor igual ao da Fase 13: estado de 24 h a partir de vazio, chuva prevista do rain_v1 com o pico do rain_v1p, lâmina de
  15 cm (`FC.HCRIT_CM`), ALERTA no q50 e ATENÇÃO no q95, dia de Recife (`America/Recife`).
- Constantes fixadas pelo desenho: C = 0,86; `Q = C·i_eq·A / 3,6·10⁶` m³/s; ATENÇÃO com `0,6·i_eq`; grade
  i_eq ∈ {20, 30, 40, 50, 60, 80, 100, 130} mm/h; FORTE = soma de 60 min ≥ 25,15 mm; preamar máxima de 2026 = 2,59 m NR =
  1,769 m no MDT (`cota_MDT = maré_NR − 0,821`); caminho a jusante de até 2 km; A_rede proposto 0,5 km².
- O pré-registro (Task 1) é commitado antes de qualquer conta com rótulo. A emenda 1 (Task 6), com o i_eq, é commitada antes
  da etapa 2.
- Falta de dado vira motivo escrito (`SEM_DRENAGEM`, `SEM_DADO`), nunca zero.
- Documentos em português do Brasil, todo número com origem (skill `mapi-docs-style`).
- Fora deste plano: a etapa 3 (locais com relato, plano à parte) e os acréscimos do Recife (seção 5.7 do desenho).

## Review Focus

1. Drenagem acima da rua ou da preamar: `B10.fator_carga` lança `ValueError` com rua ≤ soleira. O núcleo devolve fator 1
   com motivo, sem quebrar (teste na Task 3).
2. Caminho que acaba num poço, sai da janela ou passa de 2 km antes de A_rede: `SEM_DRENAGEM`, sem fator de maré (teste na
   Task 2).
3. Dia do catálogo sem linha calculada fica fora do numerador e do denominador, e não conta como SEM_ALERTA (teste na
   Task 4).
4. Ponto sem dia com relato (Jaboatão): o Peirce do ponto fica `None`, e o somado continua calculável (teste na Task 4).
5. Dia de Recife na regra só de chuva: chuva às 01h UTC conta no dia anterior (teste na Task 4).

---

### Task 1: pré-registro

**Files:**
- Create: `docs/estudos/balde-generico/PRE-REGISTRO-BALDE-GENERICO.md`
- Modify: `docs/estudos/balde-generico/2026-11-30-balde-generico-design.md` (status → aprovado em 30/11)

- [ ] **Step 1:** criar o branch `onda16/fase14-etapas-1-2` a partir da main na api.
- [ ] **Step 2:** escrever o pré-registro com: o modelo (fórmulas da seção 5 do desenho, com os números acima); a regra de
  A_rede (Task 2); a etapa 1 (grade, Peirce por dia, as duas condições, empate, parada); a etapa 2 (mesmos dias, bootstrap
  estratificado de dias do catálogo, B = 2000, semente 20261130, percentis 2,5 e 97,5); o critério da seção 6.4; e as
  consequências conhecidas antes de rodar (curva do Derby, Jaboatão sem dia com relato, área de Jaboatão pelo
  `point_terrain`, bombas de Ibura). Hashes de entrada: `terreno.json`, `captacao_montante.json`, catálogo do ADR 0034.
- [ ] **Step 3:** commit `docs(fase14): pré-registro do balde genérico (etapas 1 e 2)`, com o plano.

### Task 2: etapa de terreno `generico`

**Files:**
- Create: `tools/terreno/generico.py`
- Create: `tools/terreno/tests/test_generico.py`
- Modify: `tools/terreno/run.sh` (etapa `generico`, lista de etapas do cabeçalho), `tools/terreno/README.md` (um item)
- Create: `docs/terreno/generico/generico.json`, `docs/terreno/generico/SHA256SUMS`

**Interfaces:**
- Consumes: `terreno.executa_whitebox(slug, arr, gtw) -> {"fill","ptr","acc"}` (arrays com anel), `terreno.WBT_DIR`,
  `terreno.par_do_whitebox(ptr, valido)`, `canais.le_geojson`, `canais.linhas`, `canais.Mdt`.
- Produces: `generico.json` = `{"pontos": {slug: {...}}, "conferencia_esig": {...}, "a_rede_km2": float, "params": {...},
  "hashes": {...}, "imagem_gdal": str}`. Por ponto: `x`, `y`, `rua_mdt_m`, `drenagem` (por A_rede candidato, chave em km²
  como texto: `x`, `y`, `cota_mdt_m`, `caminho_m`, `dist_euclid_m`, `dist_esig_m`, `bacia_toca_borda`, `motivo`),
  `soleira_mdt_m` e `hand_m` (do A_rede escolhido, `None` sem drenagem) e `motivo`.

Constantes: `RES_M = 2.0`, `JANELA_M = 6000.0`, `MAX_CAMINHO_M = 2000.0`, `A_REDE_CANDIDATOS_KM2 = (0.1, 0.25, 0.5, 1.0,
2.0)`, `A_REDE_PROPOSTO_KM2 = 0.5`, `RAIO_RUA_M = 3.0`, `LIMITE_ESIG_M = 50.0` (o mesmo raio de "canal ao lado" da Fase 13),
`MINIMO_CONFERE = 3`, `CONFERE_ESIG = ("AV_RECIFE_IBURA", "CIN_UFPE", "AGAMENON_DERBY", "MASCARENHAS_IMBIRIBEIRA")`,
`COORDENADAS = env COORDENADAS ou /tools/terreno/pontos_criticos.csv`.

- [ ] **Step 1: testes que falham** em `tests/test_generico.py`:
  - `test_caminho_para_na_primeira_celula_com_area`: linha 1×6 com ptr = 2 (leste) e acc_m2 = [4, 8, 12, 600, 900, 1000],
    `a_rede_m2=500`, `res_m=2` → célula (0, 3), `comprimento_m == 6.0`, motivo `None`.
  - `test_caminho_diagonal_conta_raiz_de_dois`: diagonal SE (ptr = 4) de 3 passos até a área → `comprimento_m ==
    pytest.approx(3 * 2 * math.sqrt(2))`.
  - `test_caminho_sem_saida_antes_da_area`: ptr = 0 na terceira célula → célula `None`, motivo `SEM_DRENAGEM`.
  - `test_caminho_passa_de_2_km`: `max_m=5` com passos de 2 m e área só na quarta célula → `SEM_DRENAGEM`.
  - `test_ponto_ja_na_drenagem`: área da célula inicial ≥ a_rede → comprimento 0.
  - `test_escolhe_a_rede_proposto_quando_passa`: 0,5 com 3 de 4 a ≤ 50 m → 0.5.
  - `test_escolhe_a_rede_melhor_quando_proposto_falha`: 0,5 com 2 de 4 e 1,0 com 4 de 4 → 1.0.
  - `test_escolhe_a_rede_empate_mais_perto_do_proposto_depois_o_maior`: 0,25 e 1,0 com 3, 0,5 com 2 → 1.0.
  - `test_dist_ponto_linhas`: (0, 1) até o segmento (0,0)–(2,0) = 1; (3, 0) = 1; distância `None` conta como falha em
    `escolhe_a_rede`.
  - `test_alcanca_marca_a_bacia`: `par = [1, 2, -1, 2, -1]`, alvo 2 → `[True, True, True, True, False]`.
  - `test_cota_rua_mediana_no_raio`: grade 7×7 de 1 m, pixels a ≤ 3 m com valores conhecidos e um nodata → mediana dos
    válidos.
- [ ] **Step 2:** `tools/terreno/run.sh testes` → falham por `ModuleNotFoundError: generico`.
- [ ] **Step 3:** implementar em `generico.py`:
  - `caminho_a_jusante(ptr, acc_m2, inicio: tuple[int, int], a_rede_m2, res_m, max_m) -> dict` (`celula`,
    `comprimento_m`, `motivo`); ptr nos códigos do Whitebox (`T.WBT_DIR`, 0 = sem saída).
  - `escolhe_a_rede(dist: dict[float, dict[str, float | None]], limite_m, minimo, proposto) -> float`: o proposto se tiver
    ≥ `minimo` pontos a ≤ `limite_m`; senão o candidato com mais pontos; empate pelo menor `|log(a / proposto)|` e depois
    pelo maior.
  - `dist_ponto_linhas(x, y, linhas) -> float`, `alcanca(par, alvo: int) -> np.ndarray` (por duplicação de ponteiro),
    `cota_rua(arr, gt, x, y, raio) -> float | None`.
  - `main()`: por coordenada, a cota da rua no MDT de 1 m; a janela de 6 km a 2 m (média, `gdal.Warp` como em
    `canais.bacia_do_canal`, sem gravar a rede do cadastro); o Whitebox; o caminho a partir da célula do ponto para cada
    candidato; `cota_mdt_m` = MDT de 2 m na célula (nodata → motivo `DRENAGEM_SEM_COTA`); a distância aos eixos do ESIG
    (`MA_c1` trechos e `MA_c3` rios, em `/esig`); `bacia_toca_borda` por `alcanca`. Depois, `escolhe_a_rede` sobre
    `CONFERE_ESIG` e grava `soleira_mdt_m`, `hand_m = rua − soleira` e `motivo` do escolhido. Meta com os parâmetros, a
    imagem GDAL e o SHA-256 do mosaico, das coordenadas, dos GeoJSON e do próprio script.
  - `run.sh`: `etapa_generico` igual à `etapa_canais` (monta `/esig` com `docs/extratos/esig-drenagem/cidade`) e chama
    `etapa_whitebox` antes.
- [ ] **Step 4:** `tools/terreno/run.sh testes` → todos passam (os 25 de antes e os novos).
- [ ] **Step 5:** rodar `DADOS_JABOATAO="$RAIZ/Modelo digital terreno jaboatao " OUT="$RAIZ/terreno/onda16"
  tools/terreno/run.sh generico`. Esperado: 5 pontos, `rua_mdt_m` igual a `cota_rua_m_raio3m` de
  `terreno/onda16/ponto_terreno.csv` (Ibura 1,31), A_rede escolhido e conferência impressos. Rodar de novo e conferir o
  mesmo SHA-256.
- [ ] **Step 6:** copiar para `docs/terreno/generico/`, gravar `SHA256SUMS` e fazer o commit `feat(terreno): etapa
  generico (drenagem a jusante pelo MDT, fase 14)`.

### Task 3: núcleo na IA

**Files:**
- Create: `projeto-mapi-ai/data/generico/generico.json` (cópia da Task 2, mesmo SHA-256)
- Create: `projeto-mapi-ai/mapi_ai/flood/generico.py`
- Create: `projeto-mapi-ai/tests/test_generico.py`

**Interfaces:**
- Consumes: `generico.json` (Task 2); `CAP.CAPTACAO` (`area_qualquer_via_m2`); `terreno.json` (`area_m2`, curva);
  `CF.ponto_step`, `CF.Ponto._nivel(cfg, sc)`, `B10.fator_carga`, `B10.Terreno`.
- Produces:
  - `ParamsGenerico(slug, area_m2, area_fonte, rua_mdt_m, soleira_mdt_m, mare_entra, motivo)` (dataclass congelada);
  - `carregar(slug, area_point_terrain_m2, generico_path=GENERICO_JSON, captacao_path=CAP.CAPTACAO) -> ParamsGenerico`;
  - `q_passo_m3(i_eq_mm_h, area_m2, C=CF.C_ESC) -> float`;
  - `fator(prm, mare_mdt) -> np.ndarray`;
  - `ConfigGenerico(ter, prm, i_eq_mm_h)` com `step(V, Vc, P, mare) -> (V, Vc, None)` e `sheet_mm(V, zc)`;
  - `flags(pt, prm, i_eq) -> (t, alerta, atencao)`;
  - constantes `GRADE_I_EQ`, `F_ATENCAO = 0.6`, `PREAMAR_MAX_MDT_M = 2.59 - 0.821`.

- [ ] **Step 1:** criar o branch `onda16/fase14-balde-generico` na IA e copiar o JSON.
- [ ] **Step 2: testes que falham:**
  - `test_q_passo`: `q_passo_m3(60, 10_000) == pytest.approx(86.0)`.
  - `test_balde_nao_enche_com_chuva_igual_a_i_eq`: maré baixa, `P = i_eq / 6` em 30 passos → V = 0.
  - `test_fator_so_com_drenagem_abaixo_da_preamar`: soleira 2,0 → uns; soleira 0, rua 1,31, maré 1,0 →
    `sqrt(0.31 / 1.31)`.
  - `test_drenagem_acima_da_rua_nao_quebra`: soleira 1,5 e rua 1,31 → `mare_entra False`, fator uns, motivo
    `DRENAGEM_ACIMA_DA_RUA`.
  - `test_sem_drenagem_fator_um`: soleira `None` → uns e motivo `SEM_DRENAGEM`.
  - `test_step_igual_ponto_step`: `ConfigGenerico.step` dá o mesmo V que `CF.ponto_step(V, P, f, area, (), None, q)`.
  - `test_carregar_area_por_qualquer_via`: Ibura → `area_m2 == pytest.approx(10878.94, abs=0.01)` e `area_fonte ==
    "qualquer_via"`.
  - `test_carregar_sem_via_usa_point_terrain`: JSON de teste com `area_qualquer_via_m2: None` e motivo "nenhum pixel de via a
    20 m" → `area_m2 == 3088` e `area_fonte == "point_terrain"`.
  - `test_flags_atencao_usa_0_6_i_eq_no_q95`: `pt` falso que grava `(cfg.q, sc)` em `_nivel` → `[(q(i), "q50"), (q(0,6·i),
    "q95")]`, e ATENÇÃO = `lo & ~hi`.
- [ ] **Step 3:** `pytest tests/test_generico.py -q` → falham por `ImportError`.
- [ ] **Step 4:** implementar `generico.py` com as interfaces acima. `mare_entra` só quando há soleira, soleira <
  `PREAMAR_MAX_MDT_M` e soleira < rua.
- [ ] **Step 5:** `pytest -q` → todos passam (222 de antes e os novos).
- [ ] **Step 6:** commit `feat(flood): núcleo do balde genérico (fase 14)`.

### Task 4: avaliação

**Files:**
- Create: `projeto-mapi-ai/mapi_ai/flood/avaliacao_generico.py`
- Create: `projeto-mapi-ai/tests/test_avaliacao_generico.py`

**Interfaces:**
- Consumes: `CONF.nivel_do_dia`, `CONF.ADOTADAS`, `CONF.CATALOGO`, `CF.FORTE_60MIN_MM`, `CF.TZ`, `CF.dias_por_ano`,
  `CF.dias_forte_por_ano`, `generico.flags`.
- Produces:
  - `dias_catalogo(cat, slug) -> tuple[set[date], set[date]]` (com relato, sem relato; ignora `REPRISE`);
  - `peirce(alerta: set[date], com: set[date], sem: set[date]) -> dict` (`pod`, `pofd`, `peirce`, `acertos`,
    `falsos`, `n_com`, `n_sem`; `None` sem denominador);
  - `dias_avaliados(niveis: dict[date, str], com, sem) -> tuple[set[date], set[date]]` (tira os dias sem nível);
  - `regra_so_chuva(serie: pd.Series) -> dict[date, str]`;
  - `escolhe_i_eq(linhas: list[dict], forte: float) -> int | None`;
  - `ic_peirce(linhas, modelo, slugs, n=2000, semente=20261130) -> tuple[float, float]` e
    `ic_diferenca(linhas, a, b, slugs, n, semente)`, com linhas `{"tipo", "dia", "slug", <modelo>: nível}`;
  - `etapa1() -> dict` e `etapa2(i_eq) -> dict`; CLI `python -m mapi_ai.flood.avaliacao_generico etapa1|etapa2 --i-eq N`.

- [ ] **Step 1: testes que falham:**
  - `test_peirce`: com {d1, d2}, sem {d3, d4, d5, d6}, alerta {d1, d3} → pod 0,5, pofd 0,25, peirce 0,25.
  - `test_peirce_sem_dia_com_relato`: com vazio → `pod None`, `peirce None`, `pofd` calculado.
  - `test_dia_sem_nivel_fica_fora`: `dias_avaliados(niveis, com, sem)` tira o dia ausente de `niveis` dos dois conjuntos.
  - `test_regra_so_chuva_dia_de_recife`: 30 mm às 2023-02-06 01:00 UTC → ALERTA em 2023-02-05; 6 passos de 4,3 mm → ALERTA;
    dia só com zeros → SEM_ALERTA; dia todo NaN → ausente.
  - `test_escolhe_i_eq`: i_eq 20 reprova na condição 1; 40 e 60 empatam no Peirce → 60; todos reprovam → `None`; condição 2
    reprovando sozinha também tira o valor.
  - `test_ic_peirce_reprodutivel_e_perfeito`: duas chamadas iguais; modelo que acerta todos os dias → (1,0, 1,0).
  - `test_ic_peirce_somado_com_ponto_sem_relato`: slugs com Jaboatão só sem relato → o IC sai sem erro.
- [ ] **Step 2:** `pytest tests/test_avaliacao_generico.py -q` → falham por `ImportError`.
- [ ] **Step 3:** implementar.
  - O bootstrap sorteia, com reposição e separado por tipo, os dias do catálogo (cada dia leva todos os seus pontos) e
    calcula o Peirce somado; réplica sem dia com relato é descartada.
  - `etapa1` constrói `CF.Ponto` de Ibura uma vez e, para cada i_eq, calcula dias/ano de ALERTA e de ALERTA ou ATENÇÃO, e o
    Peirce no catálogo. Grava `reports/generico/etapa1.json` com params, linhas, FORTE/ano, escolhido e os hashes de
    entrada.
  - `etapa2` faz, para os 5 pontos: genérico com o i_eq, hoje (`CONF.ADOTADAS`), só chuva, nos dias em que os três têm
    nível; Peirce e IC por ponto e somado; IC da diferença genérico − hoje e genérico − só chuva; dias/ano; e o critério
    6.4 (as três condições e `passa`). Grava `reports/generico/etapa2.json`.
- [ ] **Step 4:** `pytest -q` → todos passam.
- [ ] **Step 5:** commit `feat(flood): avaliação do balde genérico (Peirce, bootstrap, etapas)`.

### Task 5: etapa 1 em Ibura

**Files:** Create: `projeto-mapi-ai/reports/generico/etapa1.json`, `projeto-mapi-ai/reports/generico/RELATORIO.md`

- [ ] **Step 1:** `python -m mapi_ai.flood.avaliacao_generico etapa1 > reports/generico/etapa1.log`. Esperado: 8 linhas
  (uma por i_eq) e o escolhido, ou `None`.
- [ ] **Step 2:** se `None`, parar aqui: escrever o resultado no RELATORIO, fazer o commit e levar ao Lucas antes de qualquer
  transferência (seção 6.1 do desenho).
- [ ] **Step 3:** escrever a seção "Etapa 1" do `RELATORIO.md` (tabela por i_eq, com origem) e fazer o commit `docs(fase14):
  etapa 1 em Ibura`.

### Task 6: emenda 1 do pré-registro

**Files:** Modify: `docs/estudos/balde-generico/PRE-REGISTRO-BALDE-GENERICO.md`

- [ ] **Step 1:** acrescentar a "Emenda 1": i_eq escolhido, A_rede escolhido, SHA-256 do `generico.json` e do `etapa1.json`.
  Nada mais muda.
- [ ] **Step 2:** commit `docs(fase14): emenda 1 (i_eq da etapa 1) antes da etapa 2`.

### Task 7: etapa 2, transferência sem ajuste

**Files:** Create: `projeto-mapi-ai/reports/generico/etapa2.json`; Modify: `projeto-mapi-ai/reports/generico/RELATORIO.md`

- [ ] **Step 1:** `python -m mapi_ai.flood.avaliacao_generico etapa2 --i-eq <emenda 1> > reports/generico/etapa2.log`.
- [ ] **Step 2:** seção "Etapa 2" do RELATORIO: tabela por ponto (POD, POFD, Peirce e IC dos três modelos; dias/ano), o
  somado e o critério 6.4.
- [ ] **Step 3:** commit `docs(fase14): etapa 2, transferência aos 4 pontos`.

### Task 8: registro e PRs

**Files:** Create: `docs/adr/0036-balde-generico.md`; Modify: `.claude/mapi/PROGRESSO.md`,
`docs/estudos/balde-generico/2026-11-30-balde-generico-design.md`

- [ ] **Step 1:** ADR 0036 no formato da skill `mapi-docs-style`, com a decisão que o critério 6.4 der: modo sombra, ou
  resultado só da dissertação.
- [ ] **Step 2:** atualizar a linha O16-F14 do PROGRESSO e registrar o merge e o novo implante de 30/11 (sessão anterior).
- [ ] **Step 3:** revisão final do branch, depois push e PR nos dois repositórios.
