# Onda 21, fases 0 e 1 — chuva acumulada em Ibura: números reproduzidos e intervalo seco

- Data: 2026-12-14. Pedido: prompt do Lucas de 14/12/2026 (onda 21).
- Código e saídas: `projeto-mapi-ai/analysis/chuva-acumulada/` (branch `onda21/chuva-acumulada`). Um comando refaz tudo:
  `python analysis/chuva-acumulada/rodar_tudo.py`; os sha256 de cada saída estão em `saida/SHA256SUMS.txt` e não mudam
  entre execuções.
- Entradas: `data/rain/ped_10min.csv.gz` (PED até 16/11/2026 17:00 UTC, sha256 `a73d56aa…`) e
  `data/qc_pluviometros/flags.csv.gz` (QC da onda 20, sha256 `52097b53…`).
- Os 5 dias de alagamento e o limiar de 80 mm são **conferência circular**: o 80 saiu de olhar esses dias. Nada aqui
  escolhe limiar nem intervalo seco.

## 1. Fase 0: os números de referência saíram iguais

109 números conferidos; 104 a menos de 5% da referência (fonte: `saida/conferencia_fase0.csv`).

| Bloco | Referência (Lucas) | Obtido |
|---|---|---|
| Série | 4,99 anos válidos; 95,8% das horas; Areias 72%, Imbiribeira 17%, Lagoa Encantada 8% | 4,990; 95,78%; 72,1%, 17,0%, 8,1% |
| Classes, horas/ano | seco 7.616; fraca 1.043; média 104; forte 3,0 | 7.616,0; 1.043,0; 104,0; 3,01 |
| Classes, episódios/ano | 535; 553; 72; 2,8 | 535,3; 553,0; 72,4; 2,81 |
| Eventos ≥ 80 mm | 4,0/ano; 41 h; 85% começam fracos; 40% com hora forte | 4,01; 41,0; 85%; 40% |
| Eventos com hora forte | 14; 11 começam fracos; pico 14 h depois, com 40 mm caídos | 14; 11; 14 h; 39,8 mm |
| Acumulado 40 mm | 11,6/ano; 34% chegam a 80; mediana de 6 h | 11,62; 34,5%; 6 h |
| Regras (dias/ano; pega de 5) | 6 h ≥ 25: 15,6; 5. Evento ≥ 40/50/60/80: 16,8/12,4/10,0/7,4; 5 | 15,63; 5. 16,84/12,43/10,02/7,42; 5 |
| R60, hora cheia | 2,84 dias/ano | 2,81 (14 dias) |

Pedido a mais: a **R60 com janela móvel de 60 min** (passos de 10 min) liga em **4,41 dias/ano** e pega **2 de 5** dias de
alagamento (28/05/2022 e 24/04/2026). A R60 com hora cheia pega 1 de 5 (fonte: `saida/regras_gap3.csv`).

### Os 5 números acima de 5%

| Número | Referência | Obtido | Explicação |
|---|---|---|---|
| transição seco → média | 0,003 | 0,0032 | arredondamento da referência (3 casas) |
| transição fraca → forte | 0,001 | 0,0008 | idem (4 transições em 5.200 horas) |
| horas de 50 até 80 mm, mediana | 4 | 3,5 | 20 eventos: a mediana é a média dos dois do meio (3 e 4) |
| 06/02/2025, total de 24 h | 128,6 | 120,2 | sem explicação no dado: ver abaixo |
| 06/02/2025, máximo de 10 min | 1,6 | 1,37 | idem |

06/02/2025: a hora vem toda da Imbiribeira (144 leituras, nenhuma hora faltando, nenhuma leitura tirada pelo QC). Com e
sem o QC o total é 120,2 mm. Nenhuma janela de 24 h que termina entre 10:00 e 21:00 UTC dá 128,6 (a maior é 133,1, às
10:00). Em 2025 a Imbiribeira registra em passos de 0,19634 mm (1,37438 = 7 × 0,19634), não 0,2. **Pergunta:** de que
série saiu o 128,6? A conclusão não muda: o pico horário fica em 8 mm (referência 8,4) e nunca passa de 12 mm.

Convenções que reproduzem a referência, cada uma testada contra a alternativa:

- dia local = dia do **fim** da hora (com o início, evento ≥ 40 mm vai de 84 para 88 dias);
- chuva das 4 h seguintes = soma das horas **válidas** de t+1 a t+4 (com as 4 válidas, o P90 da faixa 0–10 vai de 7,87
  para 8,00);
- por ano = contagem ÷ (horas válidas ÷ 8.766).

## 2. Fase 1: o intervalo seco reprova no teste do ADR 0017

Itens 3 a 5 da fase 0 com 3, 6 e 12 h (fonte: `saida/sensibilidade_intervalo_seco.csv`, `saida/teste_adr0017.json`).

| Número | 3 h | 6 h | 12 h |
|---|---:|---:|---:|
| Eventos por ano, sem mínimo | 332,3 | 235,5 | 159,3 |
| Eventos por ano, mínimo de 1 mm (ADR 0017) | 187,4 | 152,7 | 116,0 |
| Duração média (h), mínimo de 1 mm | 6,5 | 10,7 | 19,8 |
| Eventos ≥ 80 mm por ano | 4,0 | 4,6 | 5,8 |
| Eventos ≥ 80 mm que começam fracos | 85% | 87% | 86% |
| Eventos que chegam a 40 mm por ano | 11,6 | 12,8 | 13,4 |
| ... desses, % que chegam a 80 | 34% | 36% | 43% |
| ... horas de 40 a 80 mm, mediana | 6 | 7 | 13 |
| Dias/ano com evento ≥ 40 mm | 16,8 | 22,1 | 31,7 |
| Dias/ano com evento ≥ 60 mm | 10,0 | 13,2 | 19,8 |
| Dias/ano com evento ≥ 80 mm | 7,4 | 9,6 | 15,0 |
| Dias/ano, 6 h ≥ 25 mm e R60 móvel | 15,6 e 4,4 | iguais | iguais |
| Pega dos 5 dias (regras de evento) | 5 | 5 | 5 |

**Teste do ADR 0017:** a taxa de chegada cai 52% de 3 para 12 h sem mínimo e 38% com o mínimo de 1 mm. As duas passam
de 30%. Pela regra do próprio ADR, o intervalo seco precisa de justificativa física.

Leitura:

- O que não depende do intervalo: 85% a 87% dos eventos grandes começam fracos, e as regras sem evento (6 h ≥ 25 mm, R60)
  não mudam.
- O que depende muito: a frequência da regra de acumulado. Com o mesmo X, a regra liga quase o dobro de dias com 12 h.
  Por isso X e intervalo seco têm de ser fechados juntos.
- A folga do aviso cresce com o intervalo (6, 7 e 13 h de 40 a 80 mm) porque eventos separados por 4 a 11 h secas se
  juntam. Parte dessa folga é de chuvas diferentes.

**Recomendação (não é decisão):** ficar com 6 h e justificar pela maré. A saída do canal da Av. Recife é controlada:
o leito fica abaixo da preamar, e a avenida não inunda em toda sizígia (`docs/estudos/fisica-canais/CANAIS-LEVANTAMENTO.md`).
Com a comporta fechada na preamar, o canal só esvazia na vazante. A maré do Recife é semidiurna (componente M2,
12,42 h), então uma vazante dura cerca de 6 h. Uma chuva que volta antes de uma vazante inteira encontra o canal ainda
cheio, e faz parte do mesmo evento para a drenagem. O tempo de esvaziamento medido da galeria e do canal é
`[sem fonte]`. Ele entra como pedido no pedido 06 (bombas e comportas) e na pergunta 1 de `PERGUNTAS-LUCAS.md`.

## 3. Ressalvas

- Em 2025 Areias não tem leitura. A série vem da Imbiribeira (77% das horas válidas de 2025), e 2025 tem 17,9% de horas
  com ≥ 0,2 mm, contra 11% a 14% nos outros anos completos. Um evento de maio/2025 dura 285 h com o intervalo de 3 h. Isso
  pesa na contagem de eventos de 2025 (fonte: `saida/serie_hora.csv.gz`, `saida/eventos_gap3.csv`).
- A série é de um ponto só. A regra precisa ser conferida em outro ponto antes de valer para a rede.
