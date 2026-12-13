# Onda 19 — modelo replicável gatilho × lugar × saída, com Ibura como piloto (desenho)

- Status: **ponto A aprovado** pelo Lucas em 05/12 ("faça todos": as propostas 1 a 8 da seção 5 valem como escritas). Data: 2026-12-05. Tarefa: O19-E0.
- Pedido: prompt da onda 19 colado pelo Lucas em 05/12 (base: main de 05/12, api `6f9124e`, ia `a3e508b`, front `f8ec382`,
  conferidos). Este documento diz o que se reaproveita, o que é novo e **o que no próprio pedido precisa de decisão antes da
  etapa 1** (seção 5).
- ADR: `docs/adr/0039-modelo-replicavel-gatilho-lugar-saida.md` (proposto).

## 1. As três partes

```mermaid
flowchart LR
  G["Gatilho (igual para todos)<br/>chuva do ponto, estação mais próxima<br/>1, 3, 6, 24 h; pico 30 e 60 min<br/>+ rain_v1 na versão 'previsão'"]
  L["Lugar (mesma receita, valor por ponto)<br/>ficha(lat, lon): depressão, área,<br/>HAND, canal, cota − preamar,<br/>declividade, bocas de lobo, bombas"]
  S["Lugares da cidade (etapa 3)<br/>pontos críticos citados × malha OSM<br/>→ suscetibilidade estática"]
  O["Saída (onde existir)<br/>maré prevista − cota da saída<br/>'sem saída para o mar'"]
  M["Logística hierárquica<br/>≤ 5 coeficientes fixos<br/>+ intercepto por ponto (pooling parcial)<br/>ponto novo = intercepto médio + ficha"]
  G --> M
  L --> S --> M
  O --> M
  M --> P["P(registro de alagamento no ponto-dia)<br/>em sombra, ao lado do alerta único e da R60"]
```

## 2. O que já existe e se reaproveita

| Peça | Onde | Estado |
|---|---|---|
| Chuva do ponto pela estação mais próxima, para qualquer coordenada | ADR 0037; `PointRain10MinComposer`; `point_rain_hourly_mp`; `GET /api/alerta/serie-10min.csv?metodo=MAIS_PROXIMA` | no ar desde 30/11; série 01/09/2021 a 01/11/2026 em `projeto-mapi-ai/data/chuva_ponto/MAIS_PROXIMA/` |
| Cota da rua (raio 3 m), declividade 50/100 m, profundidade da depressão, curva cota-volume | `tools/terreno/terreno.py atributos` | só para `pontos_criticos.csv`; precisa aceitar qualquer lista (como `generico.py` já faz com `COORDENADAS=`) |
| Caminho D8 até a drenagem com A_rede = 2,0 km², cota da drenagem e distância ao eixo do ESIG | `tools/terreno/generico.py` (`docs/terreno/generico/generico.json`) | já recebe qualquer lista; dá o HAND (cota da rua − cota da drenagem no MDT) |
| Bacia pela regra (c) da Fase 3 (exutório a ≤ 20 m do ponto, ≤ 6 m do eixo da via OSM) e trava da área | `tools/terreno/area_regras.py`, `trava_area.py`, `captacao.py` | só os 5 pontos; a regra é genérica |
| Canal mais próximo: distância, leito e margem no MDT | `tools/terreno/canais.py` (ESIG `MA_c1..c3`) | por ponto crítico; precisa de lista genérica |
| Macrodrenagem da cidade inteira (ESIG MA) | `docs/extratos/esig-drenagem/cidade/MA_c0..c4.geojson` | baixada (29/11) |
| Microdrenagem (bocas de lobo) | `docs/extratos/esig-drenagem/geojson/<PONTO>__MI_*.geojson` | **só 300 m em volta dos 5 pontos**; a cidade tem 175.631 elementos, 15.884 bocas de lobo (`RELATORIO-PREENCHIMENTO.md`, linha 32) |
| Bombas e comportas com fonte | `docs/extratos/bombas-comportas.csv` | 2 linhas (Ibura, Derby), de literatura 2011–2014 |
| Δ NR ↔ MDT = +0,821 m | ADR 0009, emenda 1 | o viés MDT ↔ SGB (−0,37 m, n = 17) não foi medido no terreno nu |
| Dataset ponto-dia com o rótulo da Defesa Civil a 2 km | `mapi_ai.indice.dataset()` (série do máximo: 4.858 ponto-dias, 37 positivos); `mapi_ai.ibura_v0.dataset()` (série `MAIS_PROXIMA`: 4.259 ponto-dias, 38 positivos) | o prompt cita os números da série do máximo; o gatilho novo é a `MAIS_PROXIMA` |
| Catálogo de eventos do ADR 0034 e alinhamento por notícia | `docs/sistema/ALINHAMENTO-PONTOS.md`, `docs/estudos/ibura-v0/CATALOGO-EVENTOS-IBURA.md` | regra "só o lugar" já escrita |
| Regras de antecedência e baselines | R60 e R-prev (`PRE-REGISTRO-REGRA-SO-CHUVA-2027.md`), regra 6 h ≥ 25 mm, alerta único (`alert_point_cycle`) | prontos |

## 3. O que é novo

1. **`ficha(lat, lon)`** numa só entrada do `tools/terreno`, juntando `atributos`, `generico`, regra (c) e `canais` para uma lista
   qualquer de coordenadas, com hash das entradas. Saída: uma linha por coordenada, com uma coluna por descritor e uma coluna
   `motivo_falta` por descritor.
2. **Microdrenagem da cidade inteira** (camada 0 do `BASES_DRENAGEM_RECIFE_MI`, só `TIPO = BL`, ~15,9 mil pontos), baixada
   uma vez com manifesto. Sem ela, "bocas de lobo a 100 m" não sai para os lugares da etapa 3.
3. **Lista de lugares positivos** (etapa 3) com fonte e geocodificação no eixo da via, e o **sorteio de comparação** na malha
   OSM.
4. **Modelo de suscetibilidade estático** (logística e EBM) com validação por blocos espaciais.
5. **Logística hierárquica** e o caminho "ponto novo" (só a parte comum mais a ficha).
6. **Rota de sombra, migração e aba ADMIN** (etapa 6, só se a etapa 5 passar).

## 4. Dados que limitam o desenho (medidos hoje)

Fonte: `projeto-mapi-ai/data/in1165/flood_occurrences.csv.gz`, período 01/09/2021 a 25/06/2024, raio de 2 km
(`mapi_ai.calibracao`), conta rodada em 05/12.

| Ponto | Ocorrências a 2 km | Dias com ocorrência |
|---|---|---|
| Ibura | 43 | 13 |
| Mascarenhas | 27 | 13 |
| Derby | 23 | 11 |
| CIn | 7 | 7 |
| Jaboatão | **0** | **0** |

- As 224 ocorrências do período caem em **17 dias**. Os 5 pontos dividem os mesmos dias de chuva.
- **Ibura e Mascarenhas ficam a 1,73 km e dividem 21 ocorrências**: metade das de Ibura e 78% das de Mascarenhas caem nos dois
  círculos de 2 km.
- **Jaboatão não tem rótulo nenhum.** O CKAN é da Prefeitura do Recife, e Jaboatão é outro município.
- Todos os positivos têm chuva: o menor tem 19,7 mm em 6 h (`reports/ibura_v0/RELATORIO.md`). A maré não apareceu no rótulo
  diário: razão de chances 0,70 por 0,5 m, IC95 0,28 a 2,07.
- MDT de 1 m: mosaico de 48 folhas, retângulo de 20,9 × 27,8 km (UTM 25S, 276.017–296.878 E, 9.096.713–9.124.483 N;
  `terreno/mosaico_gdalinfo.txt`). A etapa 3 só pode sortear lugares onde há MDT válido.

## 5. Pontos do pedido que precisam de decisão no ponto A

1. **Deixar um ponto de fora com o mesmo rótulo dos dois lados (etapa 5).** Com Ibura fora e Mascarenhas no treino, metade dos
   positivos de Ibura está no treino com outro nome. O teste mediria memória, não replicação.
   - **Proposta:** no treino de cada rodada, tirar as **ocorrências** a até 2 km do ponto de fora, e não só os lugares a 500 m.
     Mascarenhas fica no treino só com as 6 ocorrências que não são de Ibura. Alternativa: tratar Ibura + Mascarenhas como um
     bloco e deixar os dois de fora juntos (4 rodadas).
2. **Jaboatão no teste de deixar de fora.** Sem positivo, POD, Peirce, CSI e PR-AUC não existem. Só dá para medir falsos por
   ponto-mês.
   - **Proposta:** o critério de sucesso conta "pelo menos 3 dos 4 pontos com rótulo" e, em Jaboatão, só o teto de falsos
     (≤ 1,5 × os da regra). O texto do prompt ("4 dos 5") fica impossível de cumprir em Peirce.
3. **Quantos dados por coeficiente.** Com 17 dias diferentes, o "n efetivo" é perto de 17, não de 38. Cinco coeficientes fixos
   são cerca de 3 dias por coeficiente.
   - **Proposta:** no máximo 3 coeficientes fixos estimados nos ponto-dias:
     - gatilho: chuva de 6 h;
     - gatilho × suscetibilidade (a suscetibilidade vem pronta da etapa 3, que tem muitos lugares);
     - saída.
   - O efeito principal da suscetibilidade entra pelo intercepto do grupo, também vindo da etapa 3.
   - Fica no pré-registro D, com a conta.
4. **Intercepto por ponto com 5 grupos.** A variância entre pontos sai mal estimada com 5 grupos. O intercepto de cada ponto
   absorve sobretudo a **densidade de registro** do bairro (Ibura 43, CIn 7), não a física.
   - **Proposta:** prior fixo na variância do intercepto, escrito antes (meia-normal, escala 1 no logit), com sensibilidade a
     0,5 e 2. Declarar que o intercepto mede notificação + lugar, sem separar os dois.
5. **Versão "previsão" do gatilho.**
   - O `rain_v1` mira o maior acumulado entre as estações a até 5 km, não a mais próxima (Fase 15, achado 3).
   - Só há previsão fora da amostra no período de validação dele (`data/rain/predictions.pkl.gz`); no resto de 2021–2024, a
     previsão seria dentro da amostra de treino do `rain_v1`.
   - **Proposta:** treinar e testar só a versão "agora" nas etapas 4 e 5. A versão "previsão" entra só na sombra (etapa 6),
     com o `rain_v1` como está, e é avaliada em 2027.
6. **Saída (maré − cota da saída).**
   - A cota da saída é a soleira genérica do MDT (Ibura 0,529 m, Derby 1,444 m, Mascarenhas 1,415 m;
     `generico.json`), dentro do erro do datum (±0,37 m, ADR 0009).
   - A maré não teve efeito no rótulo diário.
   - **Proposta:** a saída entra como **um** coeficiente, com o desvio por datum como sensibilidade. Se o IC cruzar 0, ela sai
     do modelo que vai para a sombra, pela regra escrita antes.
7. **Lugares positivos da etapa 3.** A "lista dos 159 pontos" da EMLURB não está no repositório. Só o Plano de Contingência 2024
   foi citado (`docs/extratos/hidrologia-recife.md`, linha 38). Antes do ponto C, eu procuro as listas e trago o que achar,
   com fonte e data de acesso. Se houver menos de ~60 lugares geocodificáveis dentro do MDT, a etapa 3 vira só descritiva.
8. **Bombas e comportas** só têm fonte para Ibura e Derby. Para lugar novo, o descritor sai "sem informação", nunca "não tem".

### Decisão do ponto A (Lucas, 05/12/2026)

- "faça todos": valem as propostas 1 a 8 desta seção. Em resumo:
  - tirar do treino as ocorrências a 2 km do ponto de fora;
  - critério de sucesso em 3 dos 4 pontos com rótulo, mais o teto de alarmes falsos em Jaboatão;
  - no máximo 3 coeficientes fixos e prior fixo no intercepto;
  - só a versão "agora" no treino.
- **Pedido novo:** validar se o `rain_v1` melhora com um raio menor que 5 km (3 km, 2 km). Pré-registro próprio,
  `docs/estudos/raio-rain/PRE-REGISTRO-RAIO-RAIN.md`.
- **Disco:** liberar espaço, podendo apagar as imagens e refazê-las depois das mudanças.

## 6. Ordem e branches

| Etapa | Branch (api / ia / front) | Parada |
|---|---|---|
| 0 desenho | api `onda19/etapa0-desenho` | **A** |
| 1 ficha | api `onda19/etapa1-ficha` (tools/terreno, extrato do ESIG MI) | **B** |
| 2 gatilho | ia `onda19/etapa2-gatilho` | (sem parada; segue para a 3) |
| 3 suscetibilidade | api `onda19/etapa3-lugares` (lista e pré-registro), ia `onda19/etapa3-suscetibilidade` | **C** antes de treinar |
| 4 modelo conjunto | api `onda19/etapa4-preregistro`, ia `onda19/etapa4-modelo` | **D** antes de treinar |
| 5 deixar um de fora | ia `onda19/etapa5-replicacao` | **E** |
| 6 sombra e tela | ia, api (migração), front `onda19/etapa6-*` | **F** |
| 7 documentação | api `onda19/etapa7-docs` | — |
| Operação 2027 (em paralelo) | api `onda19/operacao-2027` (`docs/sistema/OPERACAO-2027.md`) | proposta, sem implante |

## 7. Fora desta onda

Nível na tela para quem não é ADMIN; desligar o modo sombra; calibrar com eventos de 2026 da imprensa; radar e satélite.
