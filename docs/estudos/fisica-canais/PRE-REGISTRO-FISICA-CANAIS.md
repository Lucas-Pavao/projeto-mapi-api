# Pré-registro — física dos canais e de Ibura e CIn no nível do alerta (onda 16, Fase 13)

- Data: 2026-11-29 · Status: **fixado antes de rodar**. Nenhuma reconstrução, ciclo ou reprodução com as regras abaixo
  foi feita até este commit.
- Tarefa: O16-F13 · Desenho: `docs/estudos/fisica-canais/2026-11-29-fisica-ibura-cin-design.md` · Levantamento:
  `docs/estudos/fisica-canais/CANAIS-LEVANTAMENTO.md` · Plano: `docs/estudos/fisica-canais/2026-11-29-fisica-ibura-cin-canais.md`.
- **Declaração:** a motivação veio de olhar a reprodução de 06/02/2023 (dia de calibração, ADR 0034). Em Ibura e no CIn o
  alerta ficou em SEM_ALERTA com 39 e 47 mm na última hora. As regras abaixo saem de fonte física (cadastro do ESIG, MDT do
  PE3D, HEC-22, Manning, Chow, Silva et al., ADR 0009). Nenhum número desse dia entra em escolha alguma. Os dias com relato
  só são olhados de novo no fim, como conferência (seção 6).

## 1. Regra A — área com captação a montante (5.1)

- Área do ponto = bacia D8 da regra (c) da Fase 3: maior acumulação a ≤ 20 m do ponto, só em pixel a ≤ 6 m de qualquer via
  de veículo (`tools/terreno/area_regras.py`), na posição atual (terrain_run 3).
- Bocas de lobo do ESIG dentro dessa bacia, cada uma com a sua bacia D8 `A_i` e a capacidade do vertedor do HEC-22
  (Eq. 4-30, SI: `Q = 1,60 L d^1,5`, com d = 0,15 m, L de 0,6 a 1,5 m e fator DAEE/CETESB de 0,5 a 0,8; igual a
  `scripts/capacidade-galeria/capacidade_efetiva.py`).
- Por passo: `Q_in = max(0, C·P·A − Σ min(cap_i·dt, C·P·A_i))`. A água captada a montante desce pelo mesmo cano: a
  capacidade no ponto passa a `min(capacidade de hoje, cano − captado)`, nunca negativa.
- ALERTA usa a ponta máxima das bocas e do cano; ATENÇÃO, a mínima (convenção do ADR 0032).

## 2. Regra B — saída afogada pela diferença de carga (5.2)

`f = sqrt(clamp((rua − max(lá_fora, soleira)) / (rua − soleira), 0, 1))`, tudo no MDT. Pela fórmula de Manning (Q ∝ √S_f,
S_f = Δh/L), o comprimento L se cancela na razão. `lá_fora` = maré prevista do porto − 0,821 m (ADR 0009, emenda 1;
cenário de viés −0,369 m só como sensibilidade) ou, com canal ao lado, o nível do canal (regra D). Substitui o fator linear
`clamp((soleira + D − maré)/D, 0, 1)` quando `refluxo_regra = CARGA`.

## 3. Regra C — galeria assoreada com fonte (5.3)

- Galeria entupida = cano com 20 cm de sedimento: **f_E = 0,6** (pela geometria, 20 cm num tubo de 0,6 m tiram 40% da
  vazão; Silva et al., 2020, Revista DAE 225, p. 156, DOI 10.36659/dae.2020.059). Substitui f_E = 0 (sem fonte).
- Ponto com dado da Central 156: a mistura do ADR 0030, `P = (1 − p_E)·1[livre] + p_E·1[entupida]`, é candidata a `NIVEL`.
- Ponto sem cadastro e sem dado da 156 (CIn, Jaboatão): a ponta mínima da faixa de capacidade passa a 0,6 × IDF(TR 2,
  Te 10 min) (CIn: 0,6 × 2,0664 = 1,240 m³/s).

## 4. Regra D — canal ao lado do ponto como segundo balde (5.4a)

- **Quem tem canal:** trecho de canal do cadastro a ≤ 50 m do ponto (`docs/terreno/canais/canais_pontos.csv`: Ibura a 13 m,
  Derby a 24 m).
- **Entrada:** `C·P·A_canal`, com C = 0,86. `A_canal` é a maior acumulação D8 a ≤ 5 m do eixo do canal, no MDT reamostrado
  a 2 m. A chuva é a do ponto. A bacia do canal já contém a do ponto, por isso a saída da galeria não é somada de novo.
- **Armazenamento:** curva cota-volume do corredor de 50 m de cada lado do eixo de todos os trechos do canal, em passos de
  5 cm até 3 m acima da base. A base é a menor cota do leito a ≤ 25 m da aproximação ao ponto (superfície da água no voo).
- **Capacidade de saída:** `VAZAO` do cadastro como central. A pessimista é `VAZAO · n_central / n_pessimista` (Manning,
  Q ∝ 1/n). Sem `VAZAO`: Manning em seção retangular com largura média, profundidade média e |declividade| do cadastro.
  Sem largura ou profundidade: canal `OFF` com motivo `SEM_SECAO`.
- **n de Manning** (Chow, 1959, *Open-Channel Hydraulics*, tab. 5-6, valores "normais"):

  | Revestimento | n central |
  |---|---|
  | Placa de concreto, bloco de concreto | 0,015 (concreto, acabamento desempenado) |
  | Alvenaria de pedra, gabião | 0,025 (alvenaria de pedra argamassada) |
  | Sem revestimento, não informado | 0,027 (terra, reto, com grama curta e pouco mato) |

  A pessimista é 0,050 ("canal sem manutenção, fundo limpo, mato nas margens") quando o trecho é "Regular" ou "Ruim", ou
  quando a observação traz lixo, vegetação ou assoreamento. Caso contrário, é igual à central.
- **Saída por passo:** `capacidade × sqrt(clamp((z − max(maré_MDT, base)) / (z − base), 0, 1))` quando z > base.
- **Comporta:** quando registrada no cadastro (Derby) ou presumida, o mar não entra e a saída é zero com a maré acima de z.
  Presumida = a rua fica abaixo da preamar máxima de 2026 (2,59 m NR) e o canal está ao lado (Ibura; ADR 0009 registra
  bombas e comportas na Av. Recife). Sem comporta: `z = max(z, maré_MDT)`.
- **Bomba:** sem cadastro e sem capacidade, vale 0 m³/s (pessimista). Isso é dito na tela e fica pendente no pedido 06.
- **Acoplamento:** com canal, o `lá_fora` da regra B é o nível do canal. A lâmina no ponto é
  `max(lâmina do ponto, (z_canal − cota_rua)·100 cm)`.
- **Derby:** sai de `TERRENO_EM_REVISAO` se a regra D for adotada para ele (seção 5).

## 5. Critério de adoção (por ponto e por regra)

- Reconstrução de 5,17 anos da chuva medida (a mesma de `reports/fatores/RELATORIO.md`), por ponto, em seis rodadas: hoje,
  cada regra sozinha (A, B, C, D) e as quatro juntas.
- Uma regra entra em `NIVEL` num ponto se, nas quatro juntas, **os dias com ALERTA por ano ≤ os dias por ano com chuva
  FORTE no ponto**. Chuva FORTE é soma móvel de 60 min ≥ 25,15 mm, a definição do rain_v1, na série `chuva-ponto-v4`.
- Se as quatro juntas falharem num ponto, a regra que mais aumenta os dias com ALERTA (rodadas isoladas) volta para `INFO`,
  e repete-se até passar.
- O que não entra em `NIVEL` fica em `INFO`, com o motivo na tela.
- Relatado também, sem decidir nada: ATENÇÃO por ponto-mês e o cenário de viés do MDT.

## 6. Depois da adoção (conferência, não escolhe nada)

Reproduzir os 13 dias com relato e os 200 sem relato do catálogo do ADR 0034 e relatar o nível por ponto, antes e depois.
Nenhum parâmetro muda por causa disso.

## 7. Limitações conhecidas antes de rodar

- O MDT é de 2016. Sobre água, ele devolve a superfície no dia do voo, não o fundo.
- A chuva da bacia do canal é a do ponto.
- Bombas e comportas não têm cadastro (pedido 06).
- Da carga da regra B, só conta o momento em que a água chega à rua.
- O critério compara frequência física com frequência de chuva forte. Não mede acerto.

## Emenda 1 (29/11, antes de qualquer reconstrução, ciclo ou reprodução)

**Bacia do canal (regra D).** A regra original pegava a maior acumulação D8 a ≤ 5 m do eixo do canal inteiro. Ela deu
7,85 km² para o canal de 1 m de Ibura e 16,7 km² para o Derby, porque caía no rio que recebe o canal. Na altura do ponto,
sem conformar o MDT ao leito, o D8 não segue o canal plano: 5,2 mil m² (Ibura) e 15 mil m² (Derby). Regra que vale:

- a rede do cadastro (279 trechos de canal e 12 rios) é gravada no MDT reamostrado a 2 m, rebaixando em 10 m os pixels
  tocados pelos eixos (*stream burning*; Saunders, 1999);
- D8 pelo Whitebox (como na etapa `atributos`);
- área = células cujo escoamento chega **primeiro** a este canal (a ≤ 5 m do eixo de algum dos seus trechos) sem passar
  antes por outro canal ou rio do cadastro. Isso exclui a vazão de rio que atravessa um canal de ligação (o Derby–Tacaruna
  liga o Capibaribe ao Beberibe).

Resultado (`docs/terreno/canais/canal_ponto.json`, SHA-256 `1d1c9827…`): Ibura 1,19 km² (não toca a borda da janela);
Derby 8,61 km² (toca a borda da janela de ~11 km, então é uma subestimativa declarada).

**Curva do corredor.** O volume é contado a partir da base: `V(z) − V(0)`. As partes do corredor abaixo da base, mais
longe do ponto, já estão com água e não contam como armazenamento.

Código: `tools/terreno/canais.py` (`grava_rede`, `rotula_destino`, `bacia_do_canal`), testes em
`tools/terreno/tests/test_canais.py` (19 passam).

## Emenda 2 (29/11, antes de qualquer reconstrução, ciclo ou reprodução)

**Regra C sem contar o sedimento duas vezes.** Onde há cano no cadastro, a ponta mínima da faixa (a da ATENÇÃO) já é o cano
com 20 cm de sedimento (`scripts/capacidade-galeria/capacidade_efetiva.py`, `manning_secao(..., SEDIMENTO_M)`). Por isso:

- a ponta mínima sempre tem o assoreamento. Onde não há cadastro (CIn e Jaboatão), isso vai num campo à parte,
  `q_min_assoreado_m3s` (CIn 1,2398 m³/s; Jaboatão 0,0465 m³/s; fator 0,6 pela geometria do tubo de 0,6 m), que a IA só
  usa com a limpeza em `NIVEL` e sem dado da 156;
- na mistura da 156, a galeria entupida (f_E = 0,6) reduz só a ponta máxima (a do ALERTA). A mínima já está assoreada.

**Regra A na posição atual** (`docs/terreno/captacao/captacao.json`): Ibura 10.879 m², sem boca de lobo a montante além das
3 da entrada (3600, 3601, 3602); CIn 82.483 m²; Mascarenhas 40.159 m²; Derby 2.721 m², com 3 bocas a montante; Jaboatão
sem pixel de via a 20 m (fica na regra de hoje).

## Emenda 3 (29/11, antes de qualquer reconstrução, ciclo ou reprodução)

**Cota da rua.** O canal ao lado do ponto passa a usar a cota da rua no raio de 3 m (`cota_rua_m_raio3m`). É a mesma de
`point_terrain.street_elevation_m`, que a API manda ao vivo: Ibura 1,31 m, Derby 2,43 m. Antes eram 1,314 m e 2,384 m, no raio
de 5 m. A regra B usa essa mesma cota. `canal_ponto.json` com SHA-256 `6f1cf179…`.

## Emenda 4 (29/11, depois da primeira rodada e antes da segunda)

Motivo: o Lucas pediu, depois do resultado (`projeto-mapi-ai/reports/fase13/RELATORIO.md`), "pode aplicar tudo e buscar as
informações necessárias". A seção "Condições que reabririam" do ADR 0035 já previa refazer a regra D com a bomba real. Esta
emenda fixa, antes da segunda rodada, o que muda e como se decide.

**1. Bombas com fonte (regra D).** Os valores vêm de `docs/extratos/bombas-comportas.md` (tabela
`docs/extratos/bombas-comportas.csv`):
- Ibura: 3 bombas, 3,0 m³/s no total (Preuss et al., 2011; Silva Junior e Silva, 2014);
- Derby: 6 bombas de 1 m³/s, 6,0 m³/s (Silva Junior, 2019; Rezende, 2013).

A rodada central (ALERTA) usa a capacidade total. A pessimista (ATENÇÃO) usa uma bomba parada (N−1): Ibura 2,0 m³/s, Derby
5,0 m³/s. A bomba soma à saída por gravidade em todo passo com água acima da base do canal, inclusive com a comporta fechada.
Isso substitui o item "Bomba" da seção 4. A comporta de Ibura continua presumida.

**2. Janela da bacia do Derby.** Se a bacia lateral tocar a borda da janela, a margem dobra (de 2,5 km para 5 km) e a conta é
refeita uma vez. Se ainda tocar, o valor fica como subestimativa declarada. Vale para os dois pontos com canal.

**3. Nome do canal.** "Av. Revife" no cadastro é lido como "Av. Recife". O nome do cadastro fica guardado em `canal_cadastro`.

**4. Decisões do Lucas, fora do critério.**
- Ibura, regra A: vai para `NIVEL`, apesar de levar a ATENÇÃO a ~194 dias por ano na primeira rodada.
- Mascarenhas, regra B (carga): vai para `NIVEL`, apesar de não cumprir o critério (21,7 contra 11,25 dias de chuva forte
  por ano). Fica registrado como desvio do procedimento.

**5. Como se decide na segunda rodada.** Mesmo critério da seção 5, com A e C fixos em Ibura e B fixo em Mascarenhas. Em
Ibura, as regras que ainda dependem do critério são B e D, testadas junto com A e C. Se as quatro juntas falharem, sai
primeiro a que mais aumenta os dias com ALERTA nas rodadas isoladas. No Derby, A, B, C e D são testadas de novo com a bomba e a
bacia nova. Nos demais pontos, nada muda, e a rodada só confere que os números se repetem.
