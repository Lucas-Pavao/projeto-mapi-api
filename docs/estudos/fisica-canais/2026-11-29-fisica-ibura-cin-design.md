# Física de Ibura e do CIn no nível do alerta (desenho)

- Data: 2026-11-29 · Status: **aprovado** ("faça as melhorias necessárias", Lucas, 29/11, junto com o pedido dos canais).
  Escolhas minhas, registradas: critério de adoção da seção 5.4 como proposto; aval do orientador **pendente** (como nas
  Fases 4 e 5), e por isso a versão nova roda só em modo sombra até ele.
- Pedido: "como base apenas nos dados meteorológicos, de manutenção de galerias, de tamanho de galerias, de altitude, maré
  entre outros, devemos conseguir predizer se vai estar alagado ou não" (Lucas, 29/11). Caminho A (completar a física de
  cada ponto, com fonte), começando por Ibura e CIn.
- Tarefa: O16-F13 (nova). Título amplo: física de Ibura, CIn e dos canais (Derby entra pela 5.4a).

## 1. Intenção

O alerta tem de sair da física do ponto: chuva medida e prevista, terreno, tamanho da galeria, manutenção e maré. O relato
da Defesa Civil não ensina o modelo; entra só como conferência no fim. Hoje Ibura e CIn não alagam nem com chuva de
dia de relato porque, onde falta dado, o modelo assume o caso mais otimista e deixa fora do nível o que não tem fonte.

## 2. O que acontece hoje (reprodução de 06/02/2023, passo das 10h30 UTC, `GET /api/admin/simulacao`, 29/11)

| | Ibura | CIn |
|---|---|---|
| Área que chega ao ponto | 1.146 m² (regra R2/c', só a via citada; `docs/arquivo/ONDA16-FASE3-PONTOS.md`, seção 3) | 82.378 m² |
| Capacidade | 0,084 a 0,335 m³/s = entrada pelas 3 bocas de lobo do ESIG (`projeto-mapi-ai/data/capacidade/capacidade_efetiva.json`); equivale a 306 a 1.222 mm/h sobre a área | 2,07 a 2,82 m³/s = projeto pela IDF, TR 2 a 10 (sem cadastro a 30/50 m); 105 a 143 mm/h |
| Maior entrada medida no dia | 66 m³/h com 11,2 mm em 10 min; sai tudo, volume 0 | 5.012 m³/h com 11,8 mm em 10 min; sai tudo |
| Maré | `INFO`: soleira 0,10 m NR, abaixo do mar médio; o fator linear fecha 100% da saída com a maré de 1,27 m; no nível daria 71 cm agora e 494 eventos em 5,17 anos (fase 3, seção 6) | não se aplica (sem saída cadastrada) |
| Manutenção (Central 156) | `INFO`: P(entupida) 44% (regime permanente); entupida = capacidade 0 (`fClogged` 0,0, sem fonte); daria 76,5 cm | sem dado (`SEM_TAXA_OU_DATA`): o campus é da UFPE, fora da 156 |
| Nível | SEM_ALERTA, 0 cm | SEM_ALERTA, 0 cm |

## 3. Metas, não metas e antimetas

- **Metas:** cada fator físico entra no nível só com fonte e com regra escrita antes de rodar; a mesma regra vale para
  todos os pontos (o efeito é medido e relatado nos 5); o que não tiver fonte continua fora do nível e dito na tela.
- **Não metas:** mudar o limiar de 15 cm ou a regra ALERTA/ATENÇÃO; o canal do Derby; a chuva de Jaboatão (vem depois).
- **Antimetas:** escolher regra ou número olhando os dias com relato; alerta que dispara em toda chuva (como as duas pontas
  pessimistas juntas, que deixaram Mascarenhas em ALERTA-ou-ATENÇÃO 27% do tempo; ADR 0032).

## 4. Caminhos considerados

- **A — completar a física com fonte (escolhido pelo Lucas, 29/11).**
- B — alertar pela faixa de incerteza sem dado novo: descartado; repete o problema dos 27% e esconde a área errada.
- C — índice empírico da Fase 5 na tela: descartado; é estatístico e saiu dos relatos, o contrário do pedido.

## 5. Desenho

### 5.1 Área com captação a montante (afeta Ibura)

A área passa a ser a bacia D8 que chega ao ponto baixo por **qualquer via** a até 20 m (regra (c) da Fase 3; Ibura
10.879 m²), **menos o que as bocas de lobo do ESIG dentro dessa bacia captam antes** (cada uma até a sua capacidade pelo
mesmo vertedor do HEC-22 já usado na entrada, `scripts/capacidade-galeria/capacidade_efetiva.py`). No balde:
`Q_in = max(0, C·P·A − Q_captado_montante)`, com `Q_captado_montante = Σ min(cap_i, C·P·A_i)` (A_i = bacia D8 da boca i,
em ordem de montante para jusante, sem contar duas vezes). A água captada a montante desce pelo mesmo cano: a capacidade
no ponto passa a `min(entrada_local, cano − Q_captado_montante)`. Ponto sem boca de lobo cadastrada na bacia: nada é
captado antes, e isso fica dito. A regra roda nos 5 pontos, na posição atual (terrain_run 3), e a área de cada um é
relatada antes e depois.

### 5.2 Saída da galeria afogada pela diferença de altura (afeta Ibura e Mascarenhas)

O fator linear `clamp((soleira + D − maré)/D, 0, 1)` ignora a carga entre a água na rua e o canal (simplificação já
declarada em `bucket10.fator_refluxo`). Pela própria fórmula de Manning já usada na capacidade (Q ∝ √S), com a saída
afogada a vazão é a livre vezes a raiz da razão entre a carga disponível e a carga com a saída livre. Com a perda de
carga `S_f = Δh/L`, o comprimento `L` se cancela na razão:
`f = sqrt(clamp((rua − max(lá_fora, soleira)) / (rua − soleira), 0, 1))`, tudo no MDT. `rua` = cota da rua (a carga que
importa é a da água chegando à rua, onde se decide os 15 cm; simplificação declarada); `lá_fora` = maré do porto levada
ao MDT pelo Δ do ADR 0009 (cenário de viés como sensibilidade) ou, com canal ao lado (5.4a), o nível do canal. Comporta e
bomba da galeria continuam não modeladas e ditas. (Emenda de 29/11, antes de qualquer conta: a versão anterior pedia `S·L`
e o comprimento da rede até a saída, que não está no cadastro; na razão ele se cancela.)

### 5.3 Manutenção no nível com fonte (afeta Ibura, Mascarenhas e, pela faixa, CIn)

- Galeria entupida deixa de ser capacidade 0: passa a ser o **tubo com 20 cm de sedimento**, que pela geometria tira 40%
  da vazão num tubo de 0,6 m (Silva et al., 2020, Revista DAE 225, p. 156; já em `capacidade_efetiva.json`). Vale onde o
  cano limita; na boca de lobo, a obstrução já está no fator DAEE/CETESB da ponta mínima (sem contar duas vezes).
- Ponto com dado da 156: mistura do ADR 0030 (`(1 − p_E)·livre + p_E·entupida`) passa de `INFO` a `NIVEL`.
- Ponto sem dado da 156 e sem cadastro (CIn): a ponta mínima da faixa passa a ser a capacidade de projeto TR 2 com o
  mesmo assoreamento (0,6 × 2,07 = 1,24 m³/s; 63 mm/h). Pedido à UFPE (Superintendência de Infraestrutura): cadastro e
  limpeza da drenagem do campus.

### 5.4a Canal ao lado do ponto (afeta Ibura e Derby; levantamento em `docs/estudos/fisica-canais/CANAIS-LEVANTAMENTO.md`)

Regra: um trecho de canal do cadastro a até 50 m do ponto liga o ponto ao canal (Ibura a 13 m, Derby a 24 m; CIn a 231 m
e Mascarenhas a 497 m ficam de fora). O canal vira um segundo balde, com a mesma conta do primeiro:

- **Entrada:** `C·P·A_canal`. `A_canal` é a bacia D8 que chega ao trecho mais a jusante do canal, no MDT reamostrado a
  2 m (declarado). A chuva é a do ponto (simplificação declarada). Entra também a saída da galeria do ponto.
- **Armazenamento:** curva cota-volume do corredor de 50 m de cada lado do eixo, no MDT, em passos de 5 cm, a partir da
  superfície da água no voo (nível de base).
- **Saída:** capacidade do canal = `VAZAO` do cadastro; sem `VAZAO`, Manning na seção do cadastro (largura, profundidade,
  declividade). O n vem do revestimento (Chow, 1959, tab. 5-6) e, em trecho "regular" ou "ruim", com lixo ou vegetação,
  vai até o n de canal obstruído (faixa: a ponta pessimista vai para a ATENÇÃO). A saída cai com a maré na foz pela mesma
  regra da 5.2.
- **Comporta:** onde o cadastro a registra (Derby) ou onde a rua fica abaixo da preamar sem transbordo diário (Ibura,
  presumida, ADR 0009), o mar não entra: a saída é zero com a maré acima do nível do canal. Sem comporta, o nível do canal
  não fica abaixo da maré. **Bomba:** sem cadastro e sem capacidade; capacidade zero (pessimista) e dito na tela; pedido 06.
- **Acoplamento:** a saída da galeria do ponto passa a ter como "lá fora" o nível do canal, e não a maré do porto. Se o
  nível do canal passa da margem, a lâmina no ponto é `max(lâmina do ponto, nível do canal − cota da rua)`.
- **Derby:** sai de `TERRENO_EM_REVISAO` se a conferência da 5.4 passar; senão continua em revisão, agora com o motivo
  medido.

### 5.4 Ordem e conferência sem relato

1. Pré-registro (`docs/PRE-REGISTRO-FISICA-IBURA-CIN.md`) com as três regras, fontes e o critério de adoção, commitado
   antes de rodar.
2. Reconstrução de 5,17 anos (e de 14 anos quando a carga da PED e o rebuild da Fase 11 terminarem), por ponto, uma regra
   de cada vez e as três juntas: ALERTA e ATENÇÃO por ponto-mês, antes e depois.
3. **Critério de adoção (proposta minha):** uma regra entra no nível de um ponto se os dias com ALERTA por ano não passam
   dos dias por ano com chuva FORTE no ponto (≥ 25,15 mm em 60 min, a definição do rain_v1); a galeria é de projeto TR 5 e
   não deveria transbordar mais vezes que a chuva forte acontece. Fora disso, fica `INFO` e o motivo vai para a tela.
4. Só então: os dias com relato (reprodução e calibração inversa) como conferência, sem mudar nada.
5. ADR 0035 com o resultado, emenda no 0030 (modos) e no 0032 (faixa sem cadastro). Versão nova do alerta
   (`flood_reg_v3`), no ar em modo sombra; tudo antes do congelamento da validação de 2027 (até 15/03/2027,
   `docs/estudos/validacao-2027/CONGELAMENTO-2027.md`).

**Declaração obrigatória no pré-registro:** a motivação veio de olhar a reprodução de 06/02/2023, dia de calibração
(ADR 0034). As regras saem de fonte física (Fase 3, ESIG, HEC-22, Manning, Silva et al.), não de ajuste a esse dia, e os
números do dia não entram em nenhuma escolha.

## 6. O que fica para quem implementa

Onde cada regra mora (`tools/terreno`, `scripts/capacidade-galeria`, `mapi_ai/bucket10.py`, `mapi_ai/flood/fatores.py`),
testes de cada conta com casos à mão, e manter `simular` e `simular_passos` idênticos quando os fatores novos estão
desligados (o teste de equivalência atual continua valendo).
