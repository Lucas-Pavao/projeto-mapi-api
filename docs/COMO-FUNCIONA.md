# Como o MAPi funciona hoje

- Data: 2026-12-13 · Base: `main` da api `3ca1da9` e da ia `e1b376d`.
- Para quem: quem nunca viu o projeto (banca, Defesa Civil, o próprio autor). Cada seção termina com o documento de
  detalhe. O que está no ar, em teste ou parado fica em [`ESTADO-ATUAL.md`](ESTADO-ATUAL.md).

## Em uma frase

O MAPi coleta chuva, maré e previsão do tempo para 5 pontos de alagamento da Região Metropolitana do Recife, prevê a chuva
das próximas horas, simula quanta água fica na rua em cada ponto e mostra num mapa se há ALERTA, ATENÇÃO ou nada.

Os 5 pontos críticos: Ibura (Av. Recife), Derby, CIn (UFPE), Av. Mascarenhas de Moraes e Jaboatão. As coordenadas e de
onde elas vêm estão em [`sistema/ALINHAMENTO-PONTOS.md`](sistema/ALINHAMENTO-PONTOS.md).

## O caminho do dado

```mermaid
flowchart LR
  subgraph api[projeto-mapi-api]
    C[1. Coleta<br>Cemaden, ANA, APAC,<br>maré DHN, Open-Meteo, INMET] --> Q[2. Limpeza<br>quarentena, QC,<br>teto físico]
    Q --> P[chuva do ponto<br>estação válida<br>mais próxima, 10 min]
    P --> CI[ciclo do alerta<br>por ponto]
    CI --> E[estado e transições<br>gravados]
  end
  subgraph ai[projeto-mapi-ai]
    R[3. Previsão de chuva<br>rain_v1: q50 e q95<br>em 1, 3 e 6 h] --> B[4. Balde a 10 min<br>lâmina na rua]
    B --> N[5. Nível<br>ALERTA / ATENÇÃO /<br>SEM ALERTA / SEM DADO]
  end
  CI -- POST /v1/flood/forecast --> R
  N --> E
  E -- SSE /api/stream --> F[6. Tela<br>projeto-mapi-front<br>mapa e cartões]
```

## 1. Coleta

A api roda tarefas agendadas que buscam cada fonte e gravam o dado bruto com hash, antes de qualquer conta
(ADR 0006). Tudo fica em UTC no banco; o horário de Recife só aparece na tela (ADR 0001).

| O quê | Fonte | Para quê |
|---|---|---|
| Chuva medida ao vivo e histórica | Cemaden (ao vivo e PED), ANA, APAC | entrada do balde e alvo da previsão |
| Maré | tábua da DHN (Porto do Recife) e reserva harmônica | refluxo nos pontos com saída para o mar ou canal |
| Previsão numérica | Open-Meteo (rodadas, ensembles, ECMWF IFS 9 km) | entradas da previsão de chuva |
| Avisos e previsão oficial | INMET | horizonte do dia na tela |
| Radar | APAC (só gravado; não entra no alerta) | estudos |

Detalhe: [`sistema/INGESTAO.md`](sistema/INGESTAO.md) (como cada fonte entra), [`sistema/FONTES-E-LICENCAS.md`](sistema/FONTES-E-LICENCAS.md)
(licença e citação), [`sistema/MODELO-DE-DADOS.md`](sistema/MODELO-DE-DADOS.md) (tabelas).

## 2. Limpeza

- Leitura que falha na validação vai para quarentena; nada é apagado (ADR 0006).
- Controle de qualidade ao vivo: pico isolado e checagem espacial mensal (ADR 0028); teto físico nas views da chuva
  canônica (migração V55).
- A mesma estação física que aparece em duas fontes vira uma só (estação canônica, ADR 0023).
- **Chuva do ponto:** a estação válida mais próxima, em passos de 10 min (ADR 0037, desde 30/11). O máximo entre as
  estações a até 5 km continua calculado ao lado.
- O QC por leitura da onda 20 (ADRs 0041 a 0047) roda fora do ar, só para os estudos.

Detalhe: [`sistema/INGESTAO.md`](sistema/INGESTAO.md), [`sistema/EVENTOS-DE-CHUVA.md`](sistema/EVENTOS-DE-CHUVA.md)
(o que é chuva FORTE: ≥ 25,15 mm em 60 min, ADR 0017).

## 3. Previsão de chuva

- A ia serve o `rain_v1` em `POST /v1/forecast/rain`. Ele prevê a chuva **medida** no ponto em 1, 3 e 6 h, com quantis
  q50, q80 e q95. Não usa rótulo de alagamento.
- Resultado no teste: avisa um evento FORTE 20 min antes em mediana (IC 95%: 10 a 40 min), sempre com a chuva já caindo
  no ponto (fonte: ia `reports/v4/rain/RELATORIO.md`).
- O q95 cobre 96% a 97% das horas na média, mas falha quando a chuva forte vem depois: 19% a 41% (estudo
  [`estudos/cqr-rain-v1/`](estudos/cqr-rain-v1/)).
- Uma conferência semanal compara o `rain_v1` com a persistência
  ([`estudos/conferencia-semanal-rain/`](estudos/conferencia-semanal-rain/)).
- O `rain_v2` (0 a 4 h, onda 20) não está no ar: acertou a quantidade de chuva, mas não avisou o pico (0 de 129 casos de
  ATENÇÃO no teste de 2026; [`estudos/rain-v2/VEREDITO-RAIN-V2.md`](estudos/rain-v2/VEREDITO-RAIN-V2.md)).

Detalhe: [README da ia](https://github.com/Lucas-Pavao/projeto-mapi-ai/blob/main/README.md), seção "Modelos".

## 4. Balde

O balde é um modelo físico, sem treino: a rua de cada ponto é um recipiente que recebe a chuva da área contribuinte e
perde água pela galeria.

- Roda a cada 10 min, com 24 h de chuva medida antes e a chuva prevista (q50 e q95) depois (ADR 0027).
- A capacidade da galeria é uma faixa por ponto, com fonte no cadastro ESIG: Q_max e Q_min (ADR 0032).
- A maré entra como refluxo nos pontos com saída cadastrada; a limpeza da Central 156 só informa (ADR 0030).
- Cada ponto tem as suas regras de captação, carga, assoreamento e canal (ADR 0035, onda 16, Fase 13).
- Alagamento = lâmina de 15 cm na rua (`sistema/PARAMETROS-MODELO-FISICO.md`).

Detalhe: [`sistema/PARAMETROS-MODELO-FISICO.md`](sistema/PARAMETROS-MODELO-FISICO.md) (cada parâmetro e a fonte),
[`sistema/TERRENO-PE3D.md`](sistema/TERRENO-PE3D.md) (cota, declividade e bacia pelo LiDAR),
[`sistema/FICHA-DO-LUGAR.md`](sistema/FICHA-DO-LUGAR.md) (descritores de qualquer coordenada).

## 5. Alerta

| Nível | Quando |
|---|---|
| ALERTA | a lâmina do cenário q50, com a galeria em Q_max, chega a 15 cm |
| ATENÇÃO | só a lâmina do cenário q95, com a galeria em Q_min, chega a 15 cm |
| SEM ALERTA | nenhuma das duas chega |
| SEM DADO | sem estação válida, leitura velha (mais de 15 min), fonte parada, ia fora ou maré ausente; sempre com o motivo, nunca vira "sem alerta" (ADRs 0026 e 0030) |

- A api chama a ia a cada ciclo, grava o estado e as transições (liga, sobe, desce, desliga) e manda pela SSE
  (ADRs 0026 e 0030).
- **Modo sombra:** o alerta roda ao vivo e é conferido todo dia às 03:35 UTC, mas só o ADMIN vê. Ninguém de fora recebe
  aviso (`mapi.alerta.shadow=true`, `sistema/API.md`, seção 2.11).
- Para a validação de 2027, a candidata a alerta principal é uma regra só de chuva: ≥ 25,15 mm em 60 min na estação mais
  próxima. O balde passa a explicar o porquê (ADR 0038, [`estudos/validacao-2027/`](estudos/validacao-2027/)).
- Onda 21, emenda aprovada em 14/12/2026: a R-ACUM liga quando a chuva somada no evento passa X mm, com X fixado pela
  frequência e não pelos alagamentos. Ela entra junto com a R60, na candidata única "R60 ou R-ACUM", com intervalo seco
  de 6 h. X = 90 mm é proposta a fechar com o Prof. Paulo (ADR 0051, [`estudos/chuva-acumulada/`](estudos/chuva-acumulada/)).

## 6. Tela

O front (`projeto-mapi-front`, React e MapLibre) mostra o mapa com os pontos, os pluviômetros, a chuva medida e prevista,
o terreno, o cartão de cada ponto com o nível e os 3 motivos, e a tela Modelo. Ele lê a api por REST com JWT e recebe o
alerta pela SSE (ADR 0012). A página pública "Minha rua" não pede login (ADR 0013).

Detalhe: [`sistema/API.md`](sistema/API.md) (todas as rotas, papéis e contratos).

## Onde está cada decisão

- Por que cada peça é assim: [`adr/`](adr/), um arquivo por decisão.
- O que foi testado e não entrou (satélite, radar, dia de risco, balde genérico, modelo replicável e outros):
  [`estudos/`](estudos/).
- Termos: [`sistema/GLOSSARIO.md`](sistema/GLOSSARIO.md).
