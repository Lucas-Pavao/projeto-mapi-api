# Física de Ibura, CIn e dos canais no nível do alerta: plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** fazer o alerta por ponto responder à física que faltava: área com captação a montante, saída afogada pela
diferença de carga, galeria assoreada com fonte e o canal ao lado do ponto como segundo balde. Cada regra entra no nível
de um ponto só se passar no critério pré-registrado.

**Architecture:** os números por ponto saem de scripts versionados na api (terreno no container GDAL e cadastro do ESIG) e
vão para arquivos JSON na IA (`data/canais/`, `data/capacidade/`), como já acontece com `capacidade_efetiva.json`. A IA
ganha `mapi_ai/canal.py` e fatores novos em `bucket10.py` e `flood/fatores.py`, todos desligados por padrão (com tudo
`OFF`, a resposta é idêntica à do `flood_reg_v2`). A API manda os modos por ponto pela `AlertaProperties`. A
reconstrução de 5 anos decide, pelo critério, o que entra no nível.

**Tech Stack:** Python 3.12 (numpy, pandas, FastAPI, pytest) na IA; GDAL 3.10 por digest + numpy no container do terreno;
Java 21 / Spring Boot 3.4 na API (JUnit).

**Spec:** `docs/estudos/fisica-canais/2026-11-29-fisica-ibura-cin-design.md` e `docs/estudos/fisica-canais/CANAIS-LEVANTAMENTO.md`.

## Global Constraints

- Limiar de alagamento 15 cm e regra ALERTA (q50 com Q_max) / ATENÇÃO (q95 com Q_min) não mudam.
- Nenhuma regra, número ou modo é escolhido olhando os dias com relato; o pré-registro (Task 1) é commitado antes de rodar
  qualquer conta da Task 9.
- Referência vertical: `cota_MDT = maré_NR − 0,821` (ADR 0009, emenda 1); cenário de viés do MDT −0,369 m só como
  sensibilidade.
- A mesma regra vale para todos os pontos; o modo (`OFF`, `INFO`, `NIVEL`) é por ponto e só vira `NIVEL` pelo critério.
- Com todos os modos novos em `OFF`, a resposta de `/v1/flood/forecast` é igual à de hoje campo a campo.
- Falta de dado vira `SEM_DADO` com motivo, nunca zero (maré ausente num passo, canal sem capacidade).
- Versão nova: `flood_reg_v3`, só em modo sombra (aval do orientador pendente).
- Documentos em português do Brasil, com número e origem (skill `mapi-docs-style`); terreno pelo pipeline
  (`tools/terreno/run.sh`, skill `mapi-geo-pe3d`).

## Review Focus

- Maré `null` num passo com o canal ligado: o esperado é `SEM_DADO` / `MARE_AUSENTE`, nunca maré baixa (Task 7).
- Canal sem `VAZAO` e sem seção completa no cadastro: Manning com a seção; sem seção, canal `OFF` com motivo dito (Tasks 2 e 6).
- Nível do canal acima do topo da curva cota-volume: satura no topo e conta passos fora da curva, sem quebrar (Task 6).
- Reprodução de evento real (ADR 0034) num dia de 2023 com o canal ligado precisa da maré daquele instante (Task 8).
- Ponto sem boca de lobo cadastrada na bacia: captação a montante zero, dita na resposta (Tasks 3 e 4).

---

### Task 1: Pré-registro

**Files:**
- Create: `docs/estudos/fisica-canais/PRE-REGISTRO-FISICA-CANAIS.md`

- [ ] **Step 1:** escrever o pré-registro com as quatro regras do desenho (5.1, 5.2 com a emenda de 29/11, 5.3 e 5.4a),
  as fontes (ESIG, HEC-22 Eq. 4-30, Manning, Chow 1959 Tab. 5-6 com as linhas usadas, Silva et al. 2020 p. 156,
  ADR 0009), os valores fixos (raio de 50 m para canal ao lado, corredor de 50 m, MDT a 2 m para a bacia do canal, passo
  de 5 cm, f_E = 0,6, n central e pessimista por revestimento e conservação), o critério de adoção (dias com ALERTA por
  ano ≤ dias com chuva FORTE por ano no ponto, ≥ 25,15 mm em 60 min na série `chuva-ponto-v4`), a ordem (cada regra
  sozinha e as quatro juntas) e a declaração de que a motivação veio da reprodução de 06/02/2023.
- [ ] **Step 2:** commit `docs(pre-registro): física dos canais e de Ibura e CIn, antes de rodar (Fase 13)`.

### Task 2: Canal ao lado do ponto no terreno

**Files:**
- Modify: `tools/terreno/canais.py` (subcomando `ponto`; o atual vira `levantamento`)
- Modify: `tools/terreno/run.sh` (etapa `canais` roda os dois)
- Create: `tools/terreno/test_canais.py`
- Saída: `$OUT/canais/canal_ponto.json`, copiado para `projeto-mapi-ai/data/canais/canal_ponto.json` e `docs/terreno/canais/`

**Interfaces:**
- Produces `canal_ponto.json`: `{"pontos": {slug: {"canal", "codigo", "trechos", "distancia_m", "cota_rua_mdt_m",
  "margem_mdt_m", "base_mdt_m", "area_bacia_m2", "z_curva_m": [...], "v_curva_m3": [...], "vazao_m3s" | null,
  "largura_m", "profundidade_m", "declividade", "n_central", "n_pessimista", "comporta": "CADASTRO" | "PRESUMIDA" | null,
  "bomba_m3s": 0.0, "motivo_off": null | str}}, "params": {...}, "hashes": {...}}`; só pontos com trecho a ≤ 50 m.

- [ ] **Step 1: testes** em `tools/terreno/test_canais.py`, sem rede e sem raster:
  `test_curva_corredor` (MDT 3×3 sintético com 1 m², base 0 → V(0,05) = 9 × 0,05 m³);
  `test_mascara_corredor` (pixel a 49 m do eixo entra, a 51 m não);
  `test_n_por_revestimento` (`"Placa de Concreto"` → central 0,015; conservação `"Ruim"` → pessimista 0,050);
  `test_sem_secao_desliga` (sem `VAZAO` e sem profundidade → `motivo_off == "SEM_SECAO"`).
- [ ] **Step 2:** `tools/terreno/run.sh testes` → FAIL (funções não existem).
- [ ] **Step 3:** implementar `curva_corredor(arr, mascara, base, passo=0.05, altura=3.0) -> (z, v)`,
  `mascara_corredor(eixos, gt, shape, raio=50.0)`, `n_manning(revestimento, conservacao, obs) -> (central, pessimista)` e
  `cmd_ponto()`. A bacia do canal é a maior acumulação D8 a ≤ 5 m do eixo, no MDT reamostrado a 2 m (`gdalwarp -tr 2 2
  -r average`), com o mesmo motor Whitebox da etapa `atributos`.
- [ ] **Step 4:** `run.sh testes` → PASS; `OUT=.../terreno/onda16 DADOS_JABOATAO=... run.sh canais` gera o JSON com
  Ibura e Derby, e o meta com hashes.
- [ ] **Step 5:** commit nas duas bases (api: script e cópia em `docs/terreno/canais/`; ia: `data/canais/canal_ponto.json`).

### Task 3: Captação a montante e assoreamento no cadastro

**Files:**
- Create: `scripts/capacidade-galeria/captacao_montante.py`, `scripts/capacidade-galeria/test_captacao.py`
- Modify: `scripts/capacidade-galeria/capacidade_efetiva.py` (CIn e Jaboatão: ponta mínima × 0,6 quando sem cadastro e sem limpeza)
- Saída: `projeto-mapi-ai/data/capacidade/captacao_montante.json`, `capacidade_efetiva.json` regenerado

**Interfaces:**
- Produces `captacao_montante.json`: `{"pontos": {slug: {"area_qualquer_via_m2", "bocas": [{"objectid", "area_m2",
  "q_min_m3s", "q_max_m3s"}], "cano_q_min_m3s", "cano_q_max_m3s"}}}`; a área de cada boca vem da bacia D8 da etapa
  `area_regras` (regra (c) a 20 m) e a capacidade, do `entrada(1)` já existente.

- [ ] **Step 1: testes:** `test_boca_fora_da_bacia_nao_entra`; `test_area_ibura_regra_c` (lê `entrada/area_regras.csv`:
  Ibura 10.879 m²); `test_cin_sem_cadastro_assoreado` (CIn `q_min_m3s` = 0,6 × 2,0664 = 1,2398 ± 1e-4).
- [ ] **Step 2:** `python3 -m pytest scripts/capacidade-galeria -q` → FAIL.
- [ ] **Step 3:** implementar `bocas_na_bacia(bacia_mask, gt, bocas_geojson) -> list[dict]` e o `main()` que grava o JSON.
- [ ] **Step 4:** pytest → PASS; rodar e copiar os dois JSON para a IA.
- [ ] **Step 5:** commit nas duas bases.

### Task 4: Balde com captação a montante (IA)

**Files:**
- Modify: `mapi_ai/bucket10.py`
- Test: `tests/test_bucket10_captacao.py`

**Interfaces:**
- Produces `@dataclass(frozen=True) class Captacao: area_m2: float; bocas: tuple[tuple[float, float], ...]` (área da
  boca, capacidade em m³/s) e `cano_m3s: float`; parâmetro opcional `captacao: Captacao | None = None` em `simular`,
  `simular_passos` e `avaliar`.

- [ ] **Step 1: testes:** `test_sem_captacao_identico` (`captacao=None` dá `h` e `V` iguais aos de hoje, `np.array_equal`);
  `test_captacao_tira_entrada` (P = 10 mm, A = 10.000 m², uma boca de 1.000 m² com 1 m³/s → entrada no ponto
  = 0,86·0,01·(10.000 − 1.000) m³); `test_cano_dividido` (captado 0,4 m³/s num cano de 0,47 → capacidade no ponto
  = min(entrada, 0,07 m³/s)).
- [ ] **Step 2:** `pytest tests/test_bucket10_captacao.py -q` → FAIL.
- [ ] **Step 3:** com `captacao`, a área do terreno é `captacao.area_m2`; `Q_in = max(0, C·P·A − Σ min(cap_i·dt, C·P·A_i))`;
  a capacidade do passo é `min(q_passo, (cano_m3s − captado/dt)·dt)`, nunca negativa.
- [ ] **Step 4:** pytest da IA inteira → PASS (o teste de equivalência atual continua passando).
- [ ] **Step 5:** commit `feat(balde): captação a montante (Fase 13, regra 5.1)`.

### Task 5: Saída afogada pela diferença de carga (IA)

**Files:**
- Modify: `mapi_ai/bucket10.py`, `mapi_ai/flood/fatores.py` (campo `regra` em `Refluxo`)
- Test: `tests/test_fator_carga.py`

**Interfaces:**
- Produces `fator_carga(fora_mdt_m: np.ndarray, soleira_mdt_m: float, rua_mdt_m: float) -> np.ndarray` e
  `Refluxo.regra: Literal["LINEAR", "CARGA"] = "LINEAR"`; com `CARGA`, `prepare_refluxo` usa `fator_carga` com
  `fora = maré_NR − Δ + viés` (ou o nível do canal, Task 7).

- [ ] **Step 1: testes:** fora ≤ soleira → 1,0; fora ≥ rua → 0,0; Ibura (rua 1,31, soleira −0,72, fora 0,45)
  → `sqrt(0,86/2,03)` = 0,6509 ± 1e-4; `regra="LINEAR"` igual ao `fator_refluxo` de hoje.
- [ ] **Step 2:** pytest → FAIL. **Step 3:** implementar. **Step 4:** pytest → PASS.
- [ ] **Step 5:** commit `feat(refluxo): saída afogada pela carga (Fase 13, regra 5.2)`.

### Task 6: Canal como segundo balde (IA)

**Files:**
- Create: `mapi_ai/canal.py`, `tests/test_canal.py`

**Interfaces:**
- Produces `@dataclass(frozen=True) class Canal` com os campos do `canal_ponto.json`; `carregar(slug, path=None) -> Canal | None`;
  `capacidade_m3s(canal, cenario: Literal["central", "pessimista"]) -> float` (`VAZAO` no central e `VAZAO·n_c/n_p` no
  pessimista; sem `VAZAO`, Manning retangular `(1/n)·A·R^(2/3)·S^(1/2)`); `simular_canal(P_mm_passo, mare_mdt_m, canal,
  cenario, dt_min=10.0, C=0.86) -> dict` com `z_m`, `V_m3`, `saida_m3s`, `transbordo_cm` (por passo, em relação à rua),
  `n_fora_da_curva`.
- Saída por passo: `capacidade × sqrt(clamp((z − max(maré, base))/(z − base), 0, 1))` com `z > base`; comporta: saída 0 com
  a maré acima de z e o mar não entra; sem comporta: `z = max(z, maré)`. Bomba: `bomba_m3s` somado à saída (0 hoje).

- [ ] **Step 1: testes:** `test_seco_fica_na_base`; `test_comporta_bloqueia_na_preamar` (maré acima de z → saída 0 e z
  sobe só com a chuva); `test_sem_comporta_sobe_com_mare`; `test_transbordo_relativo_a_rua` (z = rua + 0,20 →
  `transbordo_cm` = 20); `test_satura_no_topo_da_curva` (conta `n_fora_da_curva`, sem exceção);
  `test_manning_retangular` (w 13,5, d 2,3, S 1e-4, n 0,025 → valor à mão no teste).
- [ ] **Step 2:** pytest → FAIL. **Step 3:** implementar. **Step 4:** pytest → PASS.
- [ ] **Step 5:** commit `feat(canal): canal ao lado do ponto como segundo balde (Fase 13, regra 5.4a)`.

### Task 7: Previsão com os fatores novos (IA)

**Files:**
- Modify: `mapi_ai/app.py` (`FloodForecastInput`), `mapi_ai/flood/forecast.py`, `mapi_ai/flood/fatores.py`,
  `mapi_ai/flood/config.py` (`VERSION = "flood_reg_v3"`, motivos novos)
- Test: `tests/test_flood_forecast_fase13.py`

**Interfaces:**
- Consumes Tasks 4–6. Request ganha `area_regra: Literal["VIA_CITADA", "QUALQUER_VIA_CAPTACAO"] = "VIA_CITADA"`,
  `refluxo_regra: Literal["LINEAR", "CARGA"] = "LINEAR"`, `canal_mode: Literal["OFF", "INFO", "NIVEL"] = "OFF"`.
- Produces na resposta `explanation.factors.canal = {mode, status, appliedToLevel, reason, canal, levelNowMdtM,
  overflowCm: {q50: {1,3,6}, q95: {1,3,6}}, text}` e o mesmo para `captacao` e `carga`.

- [ ] **Step 1: testes (TestClient):** `test_tudo_off_igual_v2` (corpo de hoje salvo como fixture → mesmos níveis,
  lâminas e explicação, exceto `flood_version`); `test_canal_nivel_lamina_max` (canal transbordando 20 cm acima da rua
  com o ponto em 0 → lâmina servida 20 cm e nível ALERTA); `test_canal_info_nao_muda_nivel`; `test_mare_nula_com_canal`
  → `SEM_DADO`/`MARE_AUSENTE`; `test_canal_sem_dado_ponto_sem_canal` (CIn com `canal_mode=NIVEL` → status `NAO_SE_APLICA`).
- [ ] **Step 2:** pytest → FAIL. **Step 3:** implementar: com canal, o "lá fora" da saída da galeria é o nível do canal
  (série medida e projeção de cada cenário com `capacidade.Perfil`), e a lâmina de cada passo é
  `max(lâmina do ponto, transbordo do canal)`; o canal usa a capacidade central com `p_max` (ALERTA) e a pessimista com
  `p_min` (ATENÇÃO). Explicação (tornado, contrafactual, sensibilidade) roda com os mesmos fatores ligados.
- [ ] **Step 4:** pytest da IA inteira → PASS.
- [ ] **Step 5:** commit `feat(alerta): canal, captação e carga na previsão por ponto (flood_reg_v3, Fase 13)`.

### Task 8: API manda os modos por ponto

**Files:**
- Modify: `src/main/java/com/projeto/mapi/config/AlertaProperties.java` (novo `Fisica` com
  `Map<String, PontoFisica> pontos`: `areaRegra`, `refluxoRegra`, `canalModo`), `LimpezaProperties.fEntupida` padrão 0,6,
  `FloodForecastClient.Factors` (três campos novos), `FloodForecastClientImpl` (manda a maré também quando
  `canalModo != OFF`), `AlertaCycleServiceImpl` (monta os campos), `FloodForecastMapper` e `AlagamentoPontoDTO.Factors`
  (blocos `canal`, `captacao`, `carga`)
- Test: `src/test/java/com/projeto/mapi/service/alagamento/impl/FloodForecastClientImplTest.java`,
  `src/test/java/com/projeto/mapi/service/simulacao/impl/SimulacaoServiceImplTest.java`

- [ ] **Step 1: testes:** o corpo enviado tem `canal_mode`, `area_regra`, `refluxo_regra` e `tide_nr_m` com o canal
  ligado e o refluxo `OFF`; padrão de tudo `OFF`/`VIA_CITADA`/`LINEAR` (nada muda no ar até a Task 10); a reprodução de
  um dia de 2023 monta a maré do instante simulado.
- [ ] **Step 2:** `./mvnw -q test -Dtest=...` → FAIL. **Step 3:** implementar. **Step 4:** `rm -rf target/surefire-reports
  && ./mvnw -q test` → 0 falhas (contar com a pasta limpa).
- [ ] **Step 5:** commit `feat(alerta): modos por ponto da física da Fase 13`.

### Task 9: Reconstrução e critério

**Files:**
- Modify: `mapi_ai/flood/reconstrucao.py` (aceita os fatores novos por ponto)
- Create: `mapi_ai/flood/criterio_fase13.py`, `reports/fase13/RELATORIO.md`, `reports/fase13/resultado.json`
- Test: `tests/test_criterio_fase13.py`

**Interfaces:**
- Produces `dias_forte_por_ano(serie_chuva_hora: pd.Series) -> float` (soma móvel de 60 min ≥ 25,15 mm, dias distintos /
  anos da série) e `adota(dias_alerta_ano: float, dias_forte_ano: float) -> bool` (`<=`).

- [ ] **Step 1: testes:** `dias_forte_por_ano` com série sintética de 2 anos e 3 dias fortes → 1,5; `adota(1.5, 1.5)` True;
  `adota(1.6, 1.5)` False.
- [ ] **Step 2:** pytest → FAIL. **Step 3:** implementar e rodar a reconstrução de 5,17 anos: por ponto, hoje, cada regra
  sozinha e as quatro juntas; ALERTA e ATENÇÃO por ponto-mês e dias com ALERTA por ano. **Step 4:** pytest → PASS.
- [ ] **Step 5:** relatório com a tabela por ponto e o veredito do critério; commit.

### Task 10: Adoção, documentação e implante em sombra

**Files:**
- Modify: `src/main/resources/application.yml` (modos que passaram), `AlertaProperties.flood.terrainReview` (Derby sai se o
  canal passou)
- Create: `docs/adr/0035-fisica-dos-canais-e-dos-pontos.md`; emendas nos ADRs 0030 e 0032; `.claude/mapi/PROGRESSO.md`
  (linha O16-F13); `docs/pedidos/PENDENCIAS-DE-INFORMACAO.md` (pedido à UFPE; bombas e comportas no pedido 06)

- [ ] **Step 1:** pôr em `NIVEL` só o que passou no critério; o resto em `INFO`, com o motivo.
- [ ] **Step 2:** rebuild e subida (`docker compose up -d --build mapi-api mapi-ai`); conferir `/actuator/info`, `/health`
  (`flood_version` = `flood_reg_v3`) e um ciclo ao vivo.
- [ ] **Step 3:** só agora, como conferência: reproduzir 06/02/2023 e os demais dias com relato e registrar o que mudou,
  sem mexer em nada.
- [ ] **Step 4:** ADR, emendas, PROGRESSO e pendências; commit; push e PR empilhado sobre a Fase 12 nos três repositórios.
