# Pré-registro — balde genérico, etapas 1 (Ibura) e 2 (transferência) (onda 16, Fase 14)

- Data: 2026-11-30 · Status: **fixado antes de rodar**. Até este commit não rodou nenhuma conta do balde genérico, nem com
  rótulo nem sem.
- Tarefa: O16-F14 · Desenho: `docs/estudos/balde-generico/2026-11-30-balde-generico-design.md` (aprovado pelo Lucas em 30/11:
  "aprovado, pode seguir com o plano começando por Ibura") · Plano: `docs/estudos/balde-generico/2026-11-30-balde-generico.md`.
- **Declaração:** os 18 dias com relato já foram olhados (ADR 0031, conferências das Fases 12 e 13). Por isso esta avaliação é
  de desenvolvimento. A validação limpa é a de 2027, congelada até 15/03/2027, e nada aqui a usa.

## 1. Entradas (SHA-256)

| Arquivo | SHA-256 |
|---|---|
| `projeto-mapi-ai/data/bucket10/terreno.json` (curva cota-volume e área D8 de hoje) | `e0ecde60…c9d254d` |
| `projeto-mapi-ai/data/capacidade/captacao_montante.json` (área por qualquer rua, regra A da Fase 13) | `577bf070…3223c80` |
| `projeto-mapi-ai/reports/fase13/catalogo_adr0034_2026-11-29.json` (dias do catálogo do ADR 0034) | `a94cf3c1…92082` |
| `projeto-mapi-ai/data/bucket10/serie10min_AV_RECIFE_IBURA.csv.gz` (chuva do ponto, 10 min) | `24fb1239…a299e1e3` |

A IA roda a partir do commit `ece8442` (main de 30/11). O `generico.json` da etapa de terreno entra com o hash na emenda 1.

## 2. O modelo (só chuva, maré e MDT)

Por ponto, um balde de 10 min com o motor da Fase 13 (`projeto-mapi-ai/mapi_ai/flood/criterio_fase13.py`: estado de 24 h a
partir de vazio, chuva prevista do rain_v1 com o pico do rain_v1p, nível de 15 cm, dia de Recife).

1. **Entrada:** `C·P·A`, com C = 0,86.
   - A = área que chega ao ponto por qualquer rua (`area_qualquer_via_m2`, regra (c) da Fase 3).
   - Sem pixel de rua a 20 m (Jaboatão), A = `area_m2` do `terreno.json` (D8 de hoje, também só do MDT), com o motivo
     registrado.
   - Sem bocas de lobo, sem cano do cadastro, sem bomba e sem comporta.
2. **Armazenamento:** a curva cota-volume e a `rua_rel_m` do `terreno.json`.
3. **Capacidade por passo:** `Q = C·i_eq·A / 3,6·10⁶` m³/s, vezes 600 s. ALERTA usa i_eq com o cenário q50; ATENÇÃO usa
   `0,6·i_eq` com o q95. O fator 0,6 é o do assoreamento da regra C da Fase 13 (Silva et al., 2020).
4. **Saída afogada:** `f = sqrt(clamp((rua − max(maré_MDT, soleira)) / (rua − soleira), 0, 1))`.
   - Rua = cota no raio de 3 m (mediana do MDT de 1 m).
   - Soleira = cota da drenagem a jusante no MDT (seção 3).
   - A maré entra só se a soleira existir, ficar abaixo da preamar máxima de 2026 (2,59 m NR, ou 1,769 m no MDT, com
     `cota_MDT = maré_NR − 0,821`, ADR 0009, emenda 1) e ficar abaixo da rua. Nos outros casos, f = 1 e o motivo fica
     registrado: `SEM_DRENAGEM`, `DRENAGEM_ACIMA_DA_PREAMAR`, `DRENAGEM_ACIMA_DA_RUA` ou `DRENAGEM_SEM_COTA`.

## 3. Drenagem a jusante e A_rede

- **Grade:** janela de 6 km × 6 km centrada no ponto, com o MDT reamostrado a 2 m pela média, como na bacia do canal da
  Fase 13. Não se grava a rede do cadastro.
- **Fluxo:** WhiteboxTools 2.4.0 (FillDepressions com fix_flats, D8Pointer, D8FlowAccumulation).
- **Caminho:** a partir da célula do ponto, segue o D8 até a primeira célula com área acumulada ≥ A_rede.
  - Sem saída, mais de 2 km de caminho ou célula sem cota: `SEM_DRENAGEM` ou `DRENAGEM_SEM_COTA`.
- **Soleira:** a cota do MDT de 2 m nessa célula, antes do preenchimento. HAND = rua − soleira (Rennó et al., 2008; Nobre et
  al., 2011).
- **A_rede:**
  - Candidatos: {0,1; 0,25; 0,5; 1,0; 2,0} km². Proposto: 0,5 km².
  - Conferência contra o cadastro, sem rótulo: nos 4 pontos do Recife (Ibura, CIn, Derby, Mascarenhas), a distância da célula
    de drenagem ao eixo mais próximo de canal ou rio do ESIG (`docs/extratos/esig-drenagem/cidade`, `MA_c1` e `MA_c3`).
  - Fica o 0,5 se pelo menos 3 dos 4 caírem a ≤ 50 m (o raio de "canal ao lado" da Fase 13). Se não, fica o candidato com
    mais pontos a ≤ 50 m. Empate: o mais perto de 0,5 em escala log, depois o maior.

## 4. Etapa 1 — ajuste em Ibura

- **Grade:** i_eq ∈ {20, 30, 40, 50, 60, 80, 100, 130} mm/h.
- **Dias:** os de Ibura no catálogo do ADR 0034, 13 com relato a até 2 km e 74 sem relato.
  - Dia com ALERTA = ALERTA em algum passo de 10 min no dia de Recife.
  - Dia sem nenhuma linha calculada fica fora do numerador e do denominador.
- **Medida:** Peirce = POD − POFD, com POD = dias com relato e ALERTA / dias com relato, e POFD = dias sem relato e ALERTA /
  dias sem relato.
- **Condições**, contadas na reconstrução inteira de Ibura (todas as linhas calculadas):
  1. dias com ALERTA por ano ≤ dias com chuva FORTE por ano (soma de 60 min ≥ 25,15 mm, `dias_forte_por_ano`);
  2. dias com ALERTA ou ATENÇÃO por ano ≤ 2 × dias com chuva FORTE por ano.
- **Escolha:** o i_eq de maior Peirce entre os que cumprem as duas condições. Empate: o maior i_eq.
- **Parada:** se nenhum cumprir, a etapa para e o resultado volta ao Lucas antes de qualquer transferência.

## 5. Etapa 2 — transferência sem ajuste

- O mesmo i_eq e a mesma regra nos 5 pontos, sem mudar nada por ponto.
- **Comparação**, nos mesmos dias (dias do catálogo em que os três modelos têm nível no ponto):
  - genérico;
  - modelo de hoje: as regras no ar desde 29/11 (`conferencia_fase13.ADOTADAS`);
  - só chuva: ALERTA se houve chuva FORTE no ponto no dia de Recife, pela série do ponto.
- **Medidas:** POD, POFD e Peirce por ponto e somados nos 5 pontos (contagens somadas antes da razão), e dias por ano de
  ALERTA e de ALERTA ou ATENÇÃO do genérico.
- **IC 95%:**
  - bootstrap de dias do catálogo, sorteados com reposição e separados por tipo (com relato, sem relato). Cada dia leva
    todos os seus pontos;
  - B = 2000, semente 20261130, percentis 2,5 e 97,5. Réplica sem dia com relato é descartada;
  - mesmo método para as diferenças genérico − hoje e genérico − só chuva.
- **Ponto sem dia com relato** (Jaboatão): o Peirce do ponto fica indefinido. O ponto entra no somado só pelo POFD.

## 6. Critério para virar o modelo do ar (seção 6.4 do desenho)

As três condições juntas, com os valores pontuais:

1. Peirce somado do genérico ≥ Peirce somado do modelo de hoje;
2. Peirce somado do genérico > Peirce somado da regra só de chuva;
3. dias com ALERTA por ano ≤ dias com chuva FORTE por ano em pelo menos 4 dos 5 pontos.

Se passar, o genérico vai ao modo sombra ao lado do de hoje e entra no congelamento de 2027, em plano à parte. Se não
passar, fica como resultado da dissertação e o modelo de hoje continua. Os IC são relatados, mas não decidem.

## 7. Consequências conhecidas antes de rodar

- **Derby:** a curva cota-volume do `terreno.json` vai até 2,00 m acima do fundo, e a rua fica 2,513 m acima dele (status
  `EM_REVISAO`). A lâmina do balde do ponto nunca chega a 15 cm, então o genérico não dá ALERTA no Derby. Não se corrige nesta
  fase: mudar a curva é mudar uma regra.
- **Jaboatão:** não tem dia com relato no catálogo (só os 123 sem relato) e usa a área D8 de hoje (3.088 m²).
- **Ibura:** tem canal e 3 bombas (`docs/extratos/bombas-comportas.md`). Sem elas, o núcleo deve errar para mais ali, por isso
  o julgamento vem da etapa 2.
- **Rótulo:** relato a até 2 km, só com o dia. Não prova alagamento no ponto.

## 8. O que não muda

Nada vai ao ar nesta fase: API, `forecast.py` e front ficam como estão. Mudança em qualquer item acima depois deste commit
entra como emenda numerada, com a razão, antes da etapa que ela afeta.

## Emenda 1 (30/11/2026, depois da parada da etapa 1): maré fora do núcleo

- **Decisão do Lucas**, entre três caminhos levados a ele depois da parada: "Tirar a maré do núcleo". Os outros eram
  encerrar como resultado e rodar a etapa 2 só como descrição.
- **Declaração:** esta emenda foi feita depois de ver a etapa 1 com maré, inclusive o Peirce de cada i_eq
  (`projeto-mapi-ai/reports/generico/etapa1.json`, SHA-256 `e1ecd6ba…`). Também se viu o diagnóstico sem rótulo
  (`diagnostico_etapa1.json`, `e4cb5f5f…`), que só tem dias por ano da reconstrução. Nenhum Peirce sem maré foi calculado
  antes deste commit.
- **Razão física:** a soleira genérica dá a cota da drenagem, mas não diz se ela está ligada ao mar sem bomba nem
  comporta.
  - Em Ibura há 3 bombas (`docs/extratos/bombas-comportas.md`). Com a maré pela soleira do MDT (0,529 m), a saída ficou
    fechada em 7,9% do tempo, e isso sozinho deu cerca de 108 dias de ALERTA por ano.
  - A ligação com o mar não existe para qualquer ponto, por isso a maré não fica no núcleo.
- **O que muda:**
  - No núcleo, f = 1 sempre: o item 4 da seção 2 sai do núcleo.
  - A drenagem a jusante continua calculada (`docs/terreno/generico/generico.json`, A_rede 2,0 km²).
  - A saída afogada pela maré passa a ser um acréscimo, como os da seção 5.7 do desenho: testado depois, sozinho, e só entra
    se melhorar o critério da seção 6.
- **O que não muda:** a grade, as duas condições, o empate e a parada da etapa 1; a etapa 2; o critério da seção 6. A
  etapa 1 roda de novo sem maré e grava `etapa1_emenda1.json`, sem apagar a primeira. O i_eq escolhido entra na emenda 2,
  antes da etapa 2.

## Emenda 2 (30/11/2026, antes da etapa 2): i_eq = 130 mm/h

- A etapa 1 sem maré (emenda 1) escolheu **i_eq = 130 mm/h** pela regra da seção 4. Foi o único valor da grade que cumpriu as
  duas condições: 0,00 dias de ALERTA por ano (≤ 12,73) e 12,13 dias de ALERTA ou ATENÇÃO por ano (≤ 25,46).
  - Fonte: `projeto-mapi-ai/reports/generico/etapa1_emenda1.json`, SHA-256 `44954e00…`, commit da IA `f877833`.
- **Peirce 0** em Ibura (0 de 12 dias com relato e 0 de 71 sem relato com ALERTA). Com 130 mm/h o núcleo não dá ALERTA em
  Ibura nos 4,70 anos calculados.
  - A condição 2 é a que decide: com 50 mm/h a condição 1 passa (12,35 dias), mas a ATENÇÃO liga em 215,19 dias por ano.
  - Fica registrado aqui, antes da etapa 2, que o i_eq escolhido deixa Ibura sem ALERTA.
- **Dados de entrada:** `docs/terreno/generico/generico.json` (`e024a16c…`, A_rede = 2,0 km²).
- A etapa 2 roda com 130 mm/h, sem maré, nos 5 pontos, pelas seções 5 e 6 sem mudança.
