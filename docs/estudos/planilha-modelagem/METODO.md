# Método — dados da planilha da modelagem da galeria (SPN no Mercury)

- Data: 2026-12-16. Escrito **antes** de rodar qualquer conta de chuva, maré ou ocorrência.
- Pedido: prompt do Lucas de 16/12/2026 ("dados para a nova planilha da modelagem").
- Commits de partida: api `aaf6b0a`, ia `b6d3466`, front `f8ec382` (todos na main).
- Script: `projeto-mapi-ai/scripts/planilha_modelagem.py` (branch `planilha-modelagem/dados` da ia).
- Saída: `projeto-mapi-ai/reports/planilha_modelagem/` (um CSV por aba, `README.md`, `manifest.json`, `.xlsx`).
- Hora: **UTC** em todos os arquivos. Dia local (America/Recife, UTC−3) só onde a regra fala em "dia" (abas 7 e
  contagem de dias); a coluna diz qual.

Este estudo é extração e conta descritiva. Não cria modelo, não muda nada no ar e não escolhe parâmetro olhando
rótulo de alagamento.

## 1. Regras gerais

1. **Banco só leitura.** O script lê o `mapi_db` por `docker exec mapi-db psql`, com
   `PGOPTIONS='-c default_transaction_read_only=on -c statement_timeout=...'`, e só `\copy (SELECT ...) TO STDOUT`.
   Não há usuário só de leitura no banco (só `mapi_user`); a trava é a transação `READ ONLY`. Nenhuma credencial é
   lida, impressa ou gravada: o `psql` dentro do contêiner usa o socket local.
2. **Número sem fonte** fica `[pendente: motivo; de onde viria]`. Hipótese fica com a coluna `tipo = HIPOTESE`.
3. **Rótulos** (CKAN da Defesa Civil e catálogo de Ibura) só entram na aba 7. Nenhuma conta das abas 2 a 6 lê rótulo.
4. **Citação** em toda aba com chuva do Cemaden: "DADOS DA REDE OBSERVACIONAL DO CEMADEN/MCTIC".
5. **Determinismo:** CSV com ordem fixa, `\n`, números com formato fixo; duas execuções seguidas com o mesmo banco
   dão o mesmo SHA-256. O `manifest.json` guarda o SHA de cada CSV e das entradas.
6. **Emenda:** qualquer regra mudada depois de ver dado entra na seção 10, com data e motivo.

## 2. Pontos

Os 5 pontos com `flood_points.active = true`, com as coordenadas do banco: `AV_RECIFE_IBURA` (piloto), `CIN_UFPE`,
`AGAMENON_DERBY`, `JABOATAO_CENTRO`, `MASCARENHAS_IMBIRIBEIRA`.

## 3. Aba 2 — chuva por hora

### 3.1 Série

- **Período:** horas com fim em (2021-09-01 00:00, 2026-12-01 00:00] UTC (até o último mês completo, novembro de 2026).
- **Leituras:** `canonical_rain_block_v` (PED do Cemaden quando há; senão a coleta ao vivo do Cemaden), das estações
  canônicas a até 5 km do ponto em `point_rain_neighbors_v`. É a mesma fonte do `PointRain10MinRepository` da api.
- **Tamanho do bloco:** como no `PointRain10MinComposer.blockMinutes`: início declarado (PED) ou leitura anterior da
  mesma estação canônica (ao vivo). Bloco sem tamanho ou com mais de 60 min sai (`BLOCO_SEM_TAMANHO`).
- **Espalhamento:** o bloco é dividido por igual nos `ceil(min/10)` passos de 10 min que terminam no seu fim
  (arredondado para cima ao passo). Passo que recebe bloco de mais de 10 min é marcado `long_block`.
- **Escolha no passo (`MAIS_PROXIMA`, ADR 0037):** entre as estações que cobrem o passo, a de menor distância (empate:
  menor id). Passo sem estação = lacuna (nunca zero).
- **Hora:** soma dos 6 passos com fim em (H − 1 h, H]. A hora vale **só com os 6 passos com valor**. A hora é rotulada
  pelo fim, em UTC.
- **Estação da hora:** o id da estação, se os 6 passos vêm da mesma; senão `MISTA:<a>+<b>`. Conto as horas mistas.
- **Blocos longos:** conto as horas com pelo menos um passo `long_block` e o total de chuva delas.

Diferença declarada: o rótulo do rain_v2 e a onda 21 (`mapi_ai.rain_v2.rotulos`) escolhem **uma** estação por janela
de 60 min e não espalham bloco longo. Aqui sigo o passo de 10 min do ADR 0037, como o prompt pede ("some os blocos de
10 min"). A diferença entre as duas séries de Ibura vai no resumo, como conferência.

### 3.2 QC (ADR 0041, onda 20, fase 4)

- Arquivo: `projeto-mapi-ai/data/qc_pluviometros/flags.csv.gz` (SHA-256 `52097b53…`, rodada até 2026-12-12 00:00 UTC).
  Chave: (`source`, `station_id`, fim do bloco em epoch). Leitura **no arquivo de entrada do QC e fora do de flags**
  é `OK` (nota do `manifesto.json`).
- **Entram** as leituras com nível `OK` ou `INFO`. **Saem** `SUSPEITA`, `FORA_DO_ALVO` e `ERRO`.
- **Cobertura:** leitura que não está no arquivo de entrada do QC (`entrada_leituras.csv.gz`, SHA-256 `5bc9770c…`, fora
  do git) não foi avaliada: nível `SEM_QC`. Na série principal ela **sai** (o prompt pede só `OK` ou `INFO`). Conto as
  leituras e as horas perdidas por `SEM_QC`, por ponto e por mês. Se o arquivo de entrada não estiver na máquina, o
  script para.
- **Sensibilidade (a), sem QC:** todas as leituras da view (fica só o `BLOCO_SEM_TAMANHO`, que é de estrutura).
- **Sensibilidade (b), regra antiga do máximo (ADR 0022):** maior valor entre as estações que cobrem o passo, com o mesmo
  QC da série principal. Isola o efeito do método; só para mostrar a diferença.

### 3.3 Fuso

O prompt pede a "correção de fuso da chuva da onda 20 (PR #109)". O PR #109 é o teste de fuso, e o resultado foi
**nenhuma fonte deslocada, nada a corrigir** (`docs/estudos/fuso-chuva/RESULTADO-FUSO-CHUVA.md`, seção 1): o `ts_utc`
gravado da PED e do ao vivo está certo. A ANA ficou inconclusiva, mas a série aqui não usa a ANA. Uso o `ts_utc` como
está. Isso não contradiz o prompt: a "correção" é zero.

### 3.4 Classes

| Classe | Regra (mm na hora) |
|---|---|
| SECA | = 0 |
| FRACA | > 0 e < 5 |
| MODERADA | ≥ 5 e < 25,15 |
| FORTE | ≥ 25,15 |

Divergência declarada com o ADR 0017 (status **proposto**, não aprovado): lá a hora molhada começa em 0,2 mm e a média
em 5,03 mm/h. Sigo o prompt (0 e 5, como a onda 21 também fez com o 5). Conto as horas em (0; 0,2) e em [5; 5,03) para
mostrar o tamanho da diferença.

### 3.5 Números por ponto e classe

- `horas` e `fracao_tempo` (sobre as horas válidas).
- `media_mm_h`, `mediana_mm_h`, `p90_mm_h` das horas da classe (p90 pelo método linear do numpy).
- **Permanência:** episódio = sequência máxima de horas válidas seguidas na mesma classe. Episódio que encosta numa
  lacuna ou na borda do período é censurado. Dou a média dos episódios completos e a de todos, com as contagens.
- **Entradas por ano:** trocas j → i (j ≠ i) entre duas horas válidas seguidas, divididas pelos anos válidos.
- **Anos válidos** = horas válidas ÷ 8.766 (365,25 dias), o mesmo divisor da onda 21.
- **Total anual (mm/ano)** = soma das horas válidas ÷ anos válidos, por classe e no total. Comparado com a normal do
  INMET (2.155,5 mm; ADR 0037) e a da APAC para a microrregião do Recife (1.831,6 mm; `docs/extratos/apac-climatologia.md`).
- **Cobertura:** fração de horas válidas por ano civil (UTC) e por ponto, horas mistas e horas com bloco longo.

## 4. Aba 3 — transições

- Pares (t, t + 1 h) com **as duas horas válidas**. Lacuna quebra a sequência.
- `N_ij` = trocas i → j (i ≠ j). `T_i` = horas na classe i **com a hora seguinte válida** (exposição). Também dou as
  horas totais da classe.
- `q_ij = N_ij / T_i` (1/h) e `atraso_h = T_i / N_ij` (o número do Mercury). `N_ij < 5` → `instavel = true`;
  `N_ij = 0` → sem atraso.
- **Conferência:** π com π·Q = 0 e Σπ = 1 (Q com diagonal −Σ_j q_ij), resolvido por mínimos quadrados; comparo com a
  fração de tempo da aba 2 (diferença em pontos percentuais). A permanência média que a cadeia prevê é 1/Σ_j q_ij.
- Mesma conta para as sensibilidades (a) e (b).

## 5. Aba 4 — base por ponto

- **Terreno:** `docs/terreno/ficha/ficha.csv` (SHA-256 `32b88aa0…`), todas as colunas com o motivo, e o que está no ar
  (`point_terrain` do `terrain_run` 3: cota da rua, profundidade da depressão, área contribuinte e fundo).
- **Área A usada nas taxas (editável):** `area_ponto_m2` da ficha; onde a ficha marca `TRAVA_AREA`, `area_5m_m2`
  (regra da `FICHA-DO-LUGAR.md`, seção 7). Ao lado, as outras áreas com fonte (`area_montante_50m_m2`, regra A de
  `docs/terreno/captacao/captacao.json`, área do `terrain_run` 3), para a pessoa trocar.
- **Volume da depressão V_dep (editável):** `vol_15cm_m3` da ficha (volume abaixo de rua + 0,15 m; 15 cm é a lâmina
  crítica, `PARAMETROS-MODELO-FISICO.md`, linha 9). Onde a área está travada, o `vol_15cm_m3` não vale (FICHA, seção
  7.2): uso a curva cota-volume do `terrain_run` 3 (`point_terrain_curve`) interpolada em rua + 0,15 m. Se rua + 0,15 m
  passa do topo da curva, `[pendente]`. Dou também o volume até a cota da rua.
- **Q_cap (m³/s):** a faixa em uso pela IA, `projeto-mapi-ai/data/capacidade/capacidade_efetiva.json` (ADR 0032; Ibura e
  Mascarenhas pelo ESIG; CIn e Jaboatão pela IDF, TR 2 a 10, Te 10 min). O Derby não está nesse arquivo:
  - a faixa do Derby sai da entrada das 3 bocas a montante (`docs/terreno/captacao/captacao.json` →
    `data/capacidade/captacao_montante.json`: 0,027885 a 0,111542 m³/s cada, soma das 3), com o cano sem dado. É
    **limite superior**, como em Mascarenhas;
  - o `capacidade_por_ponto.csv` (entrada 0,2789 m³/s, 0,1673 a 0,4183 com L de 0,6 a 1,5 m) vai ao lado, como
    registro, porque não tem o fator de redução.
  - mm/h equivalente = Q · 3,6·10⁶ / A, com a área A da linha (fórmula viva no `.xlsx`).
- **IDF (mm/h),** para todos os pontos: Silva e Araújo (2013), Eq. 16, `I = 1380,2176·TR^0,19369/(t + 22)^0,78201`,
  TR 2, 5 e 10 anos, t = 10 e 60 min (`PARAMETROS-MODELO-FISICO.md`), e a vazão equivalente C·I·A.
- **C:** MapBiomas não existe no projeto (só citado em `FONTES-E-LICENCAS.md`). C = 0,85, **hipótese** do prompt; ao
  lado, o 0,86 do `PARAMETROS-MODELO-FISICO.md` (linha 1, faixa 0,70 a 0,95).
- **t_arm:** 0,5 h, **hipótese** do prompt, editável.
- **Taxas, com fórmula viva no `.xlsx`:**
  - `v_ficha = (V_dep + Q_cap · 3600 · t_arm) / 5` (m³);
  - `λ_k = C · (I_k / 1000) · A / v_ficha` (fichas/h), com I_k = intensidade **média** da classe k na aba 2;
  - `μ = Q_cap · 3600 / v_ficha` (fichas/h);
  - `ρ_k = λ_k / μ`.
  - Observação: com essas fórmulas, v_ficha some em ρ_k (ρ_k = C·I_k·A / (3,6·10⁶·Q_cap)). V_dep e t_arm mudam λ e μ,
    não ρ.

## 6. Aba 5 — módulos

- **Entupimento (156), pontos do Recife:** `docs/extratos/emlurb-156/entupimento/parametros.json` (idêntico ao
  `projeto-mapi-ai/data/entupimento/parametros_156.json`), emenda 1 (bairro oficial): λ_re (1/dia), 1/λ_re (h), D_E
  (dias e h), π_E permanente, última limpeza conhecida. Jaboatão: não se aplica (fora do Recife). CIn: sem taxa.
  **Carga completa no banco:** `drainage_cleaning_coverage` (consulta só leitura); se só há o ano corrente, a carga
  completa não rodou. c_E (fração da capacidade com a galeria entupida) = 0,6, **hipótese** (`f_E` da emenda 2 do
  pré-registro da física dos canais, pela área de 20 cm de sedimento num tubo de 0,6 m).
- **Bombas e comportas:** `docs/extratos/bombas-comportas.csv`, com a fonte. MTTF e MTTR: `[pendente: pedido 12]`.
- **Maré:**
  - Extremos da tábua DHN do Porto do Recife no banco: `observation`, `DHN_TABUA_PE02` (2021-09-29 a 2025) e
    `TABUAMARE_PE02` (2026), variável `tide_height`, metros acima do NR. A tabela `tide_tables` só tem 2026.
  - Curva contínua pela interpolação por cosseno entre extremos seguidos (`CosineTideInterpolator` da api), a cada
    10 min; intervalo entre extremos > 9 h = lacuna.
  - Período: de 2021-10-01 00:00 a 2026-12-01 00:00 UTC.
  - Soleira (NR) = soleira_MDT − viés + 0,821 (ADR 0009 e `AlertaProperties.Refluxo`): Ibura −0,72 m MDT (0,101 m NR);
    Mascarenhas 0,638 m MDT (1,459 m NR); Derby −1,03 m MDT (−0,209 m NR, CG 9878 do cadastro). Cenário de viés
    −0,369 m: soleira NR + 0,369 m. CIn e Jaboatão: não se aplica (sem saída cadastrada).
  - **Fração do tempo acima da soleira** (passos de 10 min com valor).
  - **Fases do ciclo** (escolha minha, porque o prompt só fixa a "alta"): dois limiares, `hi` = soleira e
    `lo` = min(soleira, nível médio). Nível médio = 1,28 m NR (`tide_tables.mean_level`, 2026; **hipótese** de que vale
    para todos os anos). Alta: h ≥ hi. Baixa: h < lo. Enchendo: lo ≤ h < hi, subindo. Vazando: lo ≤ h < hi, descendo.
    Com a soleira abaixo do nível médio, enchendo e vazando ficam vazias e o ciclo tem duas fases. Duração média de
    cada fase = média das sequências contínuas, sem as que encostam em lacuna ou borda.
  - **Sizígia e quadratura:** ciclo = de uma baixa-mar à seguinte; amplitude = preamar do ciclo − média das duas
    baixa-mares. Sizígia: amplitude ≥ mediana de todos os ciclos; quadratura: abaixo. Fração e fases separadas assim.
    (Escolha minha: o banco não tem fase da lua.)
- **Canal (Ibura):** área da bacia (regra D, `docs/terreno/canais/canal_ponto.json`, 1,19 km²). O volume do canal entre
  fundo e margem no trecho do ponto não estava calculado. Sai de arquivos, sem tocar o banco:
  - (i) seção do cadastro: largura do trecho A (1,0 m, `canais_trechos.csv`) × profundidade média do canal (1,6 m; o
    trecho A não tem profundidade) × comprimento do trecho A (346 m);
  - (ii) pelo MDT: (margem p50 − leito p50 do trecho A, `canais_trechos.csv`) × largura × comprimento. O LiDAR vê a
    água do dia do voo, não o fundo: (ii) é só o volume acima da água de 2016;
  - (iii) curva do corredor de 50 m (todos os trechos, `canal_ponto.json`) interpolada em z = margem − base, como
    registro; não é só o trecho do ponto.
  - h_trava: cota da saída da galeria (soleira, MDT) contra a margem do canal (MDT) e a rua: h_trava = margem − soleira
    (m), a altura de água no canal acima da soleira até a margem. Dou as três cotas em MDT e NR.

## 7. Aba 6 — varredura

- Para cada ponto: grade de Q_cap com o piso, o teto e 4 valores igualmente espaçados entre eles (6 valores).
- Para cada Q e classe: ρ_k (fórmula da seção 5) e `P(cheia) = ρ⁵(1 − ρ)/(1 − ρ⁶)` (M/M/1/K, K = 5); com |ρ − 1| < 1e−9,
  P = 1/6. No `.xlsx`, as células usam fórmula que lê C, A e I_k da aba 4.

## 8. Aba 7 — validação (só conferência)

- **CKAN (Defesa Civil):** `flood_occurrence` com `event_type = 'ALAGAMENTO'` e coordenada, distância pela
  `ST_DistanceSphere` ao ponto (como `docs/estudos/chuva-acumulada/frequencia-base.sql`), até 2 km, dia local
  (America/Recife), anos 2021 a 2024. Dias distintos por ano e por ponto; dias que se repetem entre pontos. Conto também
  por precisão (logradouro ou bairro).
- **Catálogo de Ibura:** `docs/estudos/ibura-v0/CATALOGO-EVENTOS-IBURA.md` (data, período e confiabilidade, como estão).
- **Chuva de cada dia D (local),** pela série da aba 2 (passos de 10 min e horas válidas):
  - `max60_mm`: maior soma móvel de 60 min (6 passos com valor) com fim dentro do dia D;
  - `max6h_mm`: maior soma de 6 horas válidas seguidas com fim dentro do dia D;
  - `tot24_mm`: soma das 24 horas do dia D (vazio se faltar hora; dou as horas válidas);
  - `horas_mod_forte_24h_antes`: horas MODERADA ou FORTE no dia D − 1 (as 24 h antes do início de D);
  - preamar mais próxima do fim da janela do `max60`, e a maior preamar do dia (hora em UTC).
- **Todos os dias** do período, com as mesmas colunas, e o percentil de cada dia com ocorrência dentro da distribuição.
- Dias antes de 2021-09-01 ficam sem chuva (fora da série).

## 9. Aba 8 — resultados do Mercury

Só o molde: métrica, expressão, unidade e valor vazio.

## 10. Emendas

### Emenda 1 (2026-12-16, depois da primeira rodada) — chuva que veio de bloco longo

- **O que mudou:** a contagem de blocos longos da aba 2 ganhou duas colunas: horas com **chuva** vinda de bloco maior que
  10 min e os mm dessa chuva. A coluna antiga ficou com o nome `horas_com_passo_de_bloco_longo`.
- **Motivo:** na primeira rodada, 98 a 99% das horas válidas tinham algum passo de bloco longo. Quase todos são os zeros
  de 60 min da cadência seca do Cemaden (em 2022, nas estações de Areias e Imbiribeira, 11.487 dos 17.737 blocos são
  secos de 60 min; com chuva, 72% dos mm vêm em blocos de 10 min). A contagem antiga não dizia quanto da chuva dependia
  do espalhamento.
- **O que não mudou:** nenhuma regra da série, das classes ou das transições. A emenda só acrescenta colunas de relato.

### Nota (sem mudança de regra) — linhas com zero na aba 7

A tabela de dias por ano do CKAN passou a listar os 4 anos (2021 a 2024) para todos os pontos, com zero onde não há
ocorrência a 2 km. Antes, os anos sem ocorrência simplesmente não apareciam.
