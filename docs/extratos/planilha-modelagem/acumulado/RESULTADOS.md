# Acumulado da modelagem da galeria — resultados

- **Data:** 17/12/2026.
- **Método:** `docs/estudos/planilha-modelagem/METODO-ACUMULADO.md`.
  - Escrito antes de rodar: api `bfd2e58`.
  - Emendas 1 e 2 depois da primeira rodada: api `5a9c03d`.
- **Código:** ia `83fd0ed`.
  - Script: `scripts/planilha_acumulado.py`.
  - Contas: `mapi_ai/acumulado.py`.
  - Testes: `tests/test_acumulado.py`, 11.
- **Execuções:** duas seguidas deram os mesmos SHA-256 (`SHA256SUMS.txt`).
- **Série:** a principal da planilha, de 01/09/2021 a 29/11/2026.
  - Estação válida mais próxima a cada 10 min, com QC `OK` ou `INFO`.
  - O dia 30/11/2026 fica de fora, porque a série acaba às 21h locais.
- **Hora:** em UTC. `dia_local` é America/Recife.
- **Controle:** 01/01/2023 a 30/06/2024, alagamento CKAN a até 2 km.
  - Os rótulos só entram aqui e no contexto.
  - Nada disto escolhe o X da R-ACUM (ADR 0051).
- DADOS DA REDE OBSERVACIONAL DO CEMADEN/MCTIC.

## Respostas curtas

1. **O acumulado do evento, ou o de 48 h, separa melhor que a chuva de 6 h?** Não dá para dizer, em nenhum ponto.
   - **Como comparei:** com o mesmo número de alertas, em 5 pareamentos por ponto, para o evento e para o de 48 h. São 40
     pareamentos em cada versão de dia.
   - **Faixas de 95%:** as de POD e de FAR se sobrepõem em todos os 80 pareamentos.
   - **Dia do calendário:** a chuva de 6 h acerta mais em 22 dos 40 (até 3 alagamentos a mais), empata em 13 e perde em 5
     (por 1).
   - **Dia operacional:** o evento ou o de 48 h acertam mais em 20 dos 40 (1 ou 2 a mais), empatam em 15 e perdem em 5
     (por 1). Isso acontece porque a chuva de 6 h piora no dia operacional e o evento não muda.
   - **Conclusão:** com 6 a 12 alagamentos por ponto, a ordem entre as regras depende de como se corta o dia, e nenhuma
     diferença sai da faixa de 95%.
2. **Alagamentos de manhã que mudam de explicação com o dia de 07h–07h:** 2 dos 4 com hora na série.
   - Os dois são 06/02/2025 e 24/04/2026. Nos dois, a faixa da maior chuva de 6 h **piora**.
   - O motivo é que o dia operacional do alagamento das 09h começa às 07h e deixa a chuva da noite no dia anterior.
   - O acumulado do evento não muda de faixa em nenhum dos 4. O evento atravessa a meia-noite e as 07h.
   - O dia operacional, rotulado pelo início, não resolve o corte. O que resolve é medir até a hora do alagamento ou pelo
     evento.
3. **Pendências:**
   - estado das bombas em 52 das 53 linhas (pedido 12);
   - hora do alagamento no CKAN, que só tem o dia;
   - 11/04/2021, que fica antes da série de chuva e da tábua;
   - 07/07/2023, dia CKAN sem dados suficientes nos 4 pontos.

## Resumo por ponto (dia do calendário, controle)

POD e FAR com faixa de 95% de Clopper–Pearson (`controle_limiares.csv`).

| Ponto | Alagamentos no controle | R6 ≥ 50 mm: alertas, acertos | POD | FAR | Evento ≥ 100 mm: alertas, acertos | 48 h ≥ 100 mm: alertas, acertos |
|---|---:|---|---|---|---|---|
| Ibura | 12 (+1 sem dado) | 8, 5 | 0,42 (0,15–0,72) | 0,38 (0,09–0,76) | 8, 4 | 6, 4 |
| CIn | 6 (+1 sem dado) | 3, 1 | 0,17 (0,00–0,64) | 0,67 (0,09–0,99) | 5, 2 | 4, 2 |
| Derby | 10 (+1 sem dado) | 8, 4 | 0,40 (0,12–0,74) | 0,50 (0,16–0,84) | 5, 3 | 6, 2 |
| Mascarenhas | 12 (+1 sem dado) | 8, 5 | 0,42 (0,15–0,72) | 0,38 (0,09–0,76) | 6, 3 | 5, 3 |

- **A regra "6 h ≥ 50 mm"** perde mais da metade dos alagamentos e erra 3 a 4 em cada 8 alertas. Isso confirma o que
  já se sabia: cerca de 1 erro em 3 alertas e metade dos alagamentos perdida no Ibura.
- **Pareamento com X = 30 mm** (calendário):

  | Ponto | R6: alertas, acertos | Evento: limiar pareado, acertos | 48 h: limiar pareado, acertos |
  |---|---|---|---|
  | Ibura | 19, 8 | 64 mm, 6 | 75 mm, 7 |
  | CIn | 26, 5 | 54 mm, 4 | 63 mm, 4 |
  | Derby | 20, 8 | 54 mm, 6 | 66 mm, 5 |
  | Mascarenhas | 16, 7 | 75 mm, 6 | 80 mm, 5 |

- **Combinação "6 h ≥ 50 ou evento ≥ 150":** no Ibura dá 10 alertas e 6 acertos (POD 0,50, FAR 0,40). São 2 alertas e 1
  acerto a mais que a 6 h sozinha. A faixa de 95% continua larga.
- **Dia operacional:** a R6 ≥ 50 cai para 3 ou 4 acertos com 11 ou 12 alertas no Ibura, no Derby e em Mascarenhas.
  No CIn fica em 1 de 3. Com "sem hora → D − 1" são 0 a 3 acertos.
- **Ibura e Mascarenhas** usam os mesmos 13 dias de CKAN e, em boa parte do tempo, as mesmas estações (Areias e
  Imbiribeira). Não são dois testes independentes.

## Alagamentos de manhã e de madrugada (catálogo do Ibura)

| Dia | Hora (hipótese) | Máx. 6 h no dia do calendário | Máx. 6 h no dia operacional | Evento N = 6 até a hora | Horas desde o início do evento | 24 h até a hora | Preamar mais próxima |
|---|---|---|---|---|---|---|---|
| 11/07/2022 | 09h | 0,0 | 0,0 | 5,8 | 42 | vazio (lacuna) | 2,20 m |
| 06/02/2025 | 09h | 34,0 | 27,5 | 169,0 | 66 | 132,1 | 1,77 m |
| 24/04/2026 | 09h | 45,6 | 2,8 | 94,2 | 33 | 92,0 | 1,86 m |
| 23/07/2026 | 03h | 42,5 | 42,5 (dia 22) | 52,2 | 27 | 48,4 | 1,72 m |

- Unidades: mm e horas; a preamar é a altura na tábua DHN, em metros (NR).
- **11/07/2022:** a única linha com bombas registradas: pane nas 3 bombas, segundo o catálogo, sem a fonte primária. A
  chuva perto do alagamento é quase zero.
- **06/02/2025 e 24/04/2026:** o evento vinha de 33 a 66 h e passava de 90 mm na hora do alagamento. A maior chuva de 6 h
  do dia não mostra isso.
- **15/05/2025** está como "dia" no catálogo e ficou sem hora. O evento do fim do dia tinha 89,2 mm e começou 44 h
  antes.

## Limitações

- **Amostra pequena:** 6 a 12 alagamentos por ponto no controle. Toda faixa de POD tem mais de 40 pontos percentuais de
  largura.
- **07/07/2023** (CKAN em Ibura, CIn, Derby e Mascarenhas) tem de 70% a 88% dos passos válidos no dia. Fica fora das
  contas do dia (`alagamentos_sem_valor`).
- **CKAN sem hora:** os 44 dias do CKAN caem no dia operacional D. A versão "sem hora → D − 1" é a sensibilidade.
- **Hora molhada > 0 mm** (regra da R-ACUM congelada): a chuva fraca espalhada de bloco longo emenda eventos.
  - O maior evento com N = 6 dura 302 h: Ibura e Mascarenhas, de 14/05/2025 em diante, com 297 mm.
  - A mediana é de 2 mm e de 4 a 6 h.
- **Horas de tarde (15h) e madrugada (03h)** são convenção do método. A da manhã (09h) é a do prompt.
- **Preamar sem hora:** quando não há hora, a mais próxima é a do fim da maior soma de 60 min do dia, como na aba 7.

## Arquivos

| Arquivo | Conteúdo |
|---|---|
| `janelas_por_hora.csv.gz` | A.1: somas de 1 a 72 h por hora UTC, com a fração válida |
| `acumulado_por_dia.csv` | A.2 e A.3 nas duas versões de dia; B.4 (`ant3d`, `ant5d`, `ant7d`); colunas `validacao_*` só nas linhas de alagamento |
| `eventos.csv` | B.1 e B.2, N = 3, 6 e 12 |
| `eventos_dos_alagamentos.csv` | B.3 e B.4, por alagamento e N |
| `controle_limiares.csv` | C, com as faixas de 95% e os pareamentos |
| `contexto_alagamentos.csv` | D: as 53 linhas da aba 7 |
