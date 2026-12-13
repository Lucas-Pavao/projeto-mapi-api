# Fase 15, etapa chuva e checagem do portão de Ibura: plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** a série de chuva de 10 min do ponto ganha os métodos "mais próxima válida" e "média ponderada pelo inverso da
distância", sem mudar o alerta no ar. Com a série nova, uma checagem sem rótulo diz se Ibura tem chance no portão da
Fase 15.

**Architecture:**
- O `PointRain10MinComposer` (API) passa a escolher o método. O padrão MAXIMO dá exatamente a saída de hoje.
- `mapi.alerta.rain.metodo-chuva-ponto` alimenta o ciclo do alerta e a conferência diária.
- A exportação `GET /api/alerta/serie-10min.csv` aceita `metodo` e grava a distância da estação.
- A IA guarda as séries novas em `data/chuva_ponto/<metodo>/` e roda a checagem com o motor da Fase 13 e a chuva medida
  como projeção.

**Tech Stack:** Java 21 / Spring Boot 3.4 (JUnit, AssertJ); Python 3.12 (numpy, pandas, pytest).

**Spec:** `docs/estudos/validacao-2027/2026-11-30-fase15-ficha-e-balde-unico-design.md`

## Global Constraints

- Padrão `MAXIMO` em todo lugar: com ele, a série e o alerta ficam iguais aos de hoje, passo a passo.
- Raio de 5 km, controle de qualidade e regras de bloco iguais para os três métodos. Só muda a escolha no passo.
- IDW com potência 2 sobre as estações que cobrem o passo. Estação a menos de 10 m do ponto vale sozinha.
- Nenhum rótulo é usado nesta etapa.
- Aceite: Ibura em 06/02/2023 com `MAIS_PROXIMA` perto de 98,4 mm (estação a 0,70 km; consulta de 30/11).

## Review Focus

1. Passo em que a mais próxima não tem bloco: usa a próxima válida, nunca zero (teste na Task 2).
2. Estação reprovada no mês ou pico isolado continua fora nos três métodos (teste na Task 2).
3. CSV antigo lido pela IA: as colunas novas entram no fim, e `pd.read_csv` por nome continua igual (Task 3).
4. Método inválido na configuração: o Spring falha ao subir, sem cair em silêncio no padrão (teste na Task 3).

---

### Task 1: glossário e documentos

**Files:**
- Create: `docs/estudos/balde-generico/GLOSSARIO-BALDE-GENERICO.md`, o desenho e este plano.

- [ ] Definir os 9 termos com fórmula, valor em Ibura e fonte, e resolver as duas contradições (bocas de lobo; saída
  fechada). Fazer o commit.

### Task 2: métodos no compositor

**Files:**
- Modify: `src/main/java/com/projeto/mapi/service/alerta/PointRain10MinComposer.java`
- Test: `src/test/java/com/projeto/mapi/service/alerta/PointRain10MinComposerTest.java`,
  `src/test/java/com/projeto/mapi/service/alerta/impl/AlertaConferenciaServiceImplTest.java`

**Interfaces:**
- Produces:
  - `enum Metodo { MAXIMO, MAIS_PROXIMA, IDW }`;
  - `compose(blocks, monthStatus, from, to, liveFilter, Metodo)`. A assinatura antiga chama a nova com MAXIMO;
  - `Slot` ganha `Double stationKm` no fim. No IDW, `stationId = "IDW"` e `stationKm` é a da estação mais próxima que entrou.

- [ ] **Testes que falham:**
  - `maisProximaEscolheAMaisPertoMesmoComMenosChuva` (A a 0,7 km com 1,0 mm e B a 3,4 km com 3,0 mm → 1,0, A, 0,7);
  - `maisProximaPulaQuemNaoCobreOPasso`;
  - `maisProximaIgnoraEstacaoReprovadaNoMes`;
  - `idwPonderaPeloInversoDoQuadradoDaDistancia` (1,0 mm a 1 km e 4,0 mm a 2 km → 1,6);
  - `idwComEstacaoNoPontoUsaSoEla`;
  - `maximoGravaADistancia`;
  - `assinaturaAntigaEMaximo`.
- [ ] Ver os testes falharem, implementar, `mvn -q test -Dtest=PointRain10MinComposerTest,AlertaConferenciaServiceImplTest`
  verde. Fazer o commit.

### Task 3: configuração, ciclo e exportação

**Files:**
- Modify: `AlertaProperties.Rain` (`metodoChuvaPonto`, padrão `MAXIMO`), `AlertaCycleServiceImpl` (as duas chamadas),
  `AlertaConferenciaServiceImpl.checkDay`, `PointRain10MinExportService(Impl)` e `AlertaController.serie10min` (parâmetro
  `metodo` opcional; o padrão é o da configuração), `application.yml`.
- Test: `PointRain10MinExportServiceImplTest` (novo), `AlertaPropertiesMetodoTest` (novo).

- [ ] **Testes que falham:**
  - a exportação com `MAIS_PROXIMA` escreve `station_km` e `metodo`;
  - o padrão da propriedade é `MAXIMO`;
  - um valor inválido não sobe (binder).
- [ ] Implementar; `mvn -q test` inteiro verde. Fazer o commit.
- [ ] ADR 0037 (método da chuva do ponto), com status proposto: o padrão continua MAXIMO até o Lucas decidir.

### Task 4: séries novas e dias de chuva forte

- [ ] Implantar a API do branch com o padrão MAXIMO: o alerta não muda. Antes, conferir que não há carga ativa.
- [ ] Exportar os 5 pontos, de 2021-09-01 a 2026-11-01, com `MAIS_PROXIMA` e `IDW`, para
  `projeto-mapi-ai/data/chuva_ponto/<metodo>/`.
- [ ] Conferir:
  - com MAXIMO, a série sai idêntica à de `data/bucket10/` (mesmo SHA-256 do conteúdo);
  - Ibura em 06/02/2023 dá perto de 98,4 mm.
- [ ] Tabela por ponto e método: total por ano, dias de chuva forte por ano e o dia 06/02/2023.

### Task 5: checagem do portão de Ibura (sem rótulo)

**Files:**
- Create: `projeto-mapi-ai/mapi_ai/flood/checagem_fase15.py`, `tests/test_checagem_fase15.py`,
  `reports/fase15/checagem_ibura.json` e `.md`.

**Interfaces:**
- Consumes:
  - `CF.Config` (step, sheet_mm) e `B10.Terreno`;
  - `CAP.faixa`, `CAP.captacao` e `K.carregar`;
  - `F5.tide_10min`.
- Produces: `simula_continuo(cfg, mm, mare) -> np.ndarray` (lâmina em mm por passo) e `alerta_medido(lamina, passos=36) ->
  np.ndarray` (ALERTA no passo se a lâmina passa de 150 mm em algum passo de (t, t+6 h]).

- [ ] Testes: o balde contínuo dá a mesma lâmina que `Config.step` passo a passo; o ALERTA olha 6 h à frente; série com
  lacuna zera o estado e não conta.
- [ ] Rodar em Ibura as regras AC (hoje), A+B, A+B+D e D, com C_ef ∈ {0,0837; 0,3346; 0,896 (teto do cano)} m³/s, nas séries
  MAXIMO e MAIS_PROXIMA. Medir os dias de ALERTA por ano contra os dias de chuva forte da série correspondente.
- [ ] Relatório curto, depois o commit e o PR. **Parar e levar ao Lucas.**
