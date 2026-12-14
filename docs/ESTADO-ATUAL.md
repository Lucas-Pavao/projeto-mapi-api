# Estado atual do MAPi

- Atualizado em: 2026-12-14, durante a onda 21. Atualize esta página no fim de cada onda (só o que mudou).
- Fonte de cada linha: `.claude/mapi/PROGRESSO.md` (seção indicada) e os ADRs citados. O diário completo continua lá.
- Como o sistema funciona: [`COMO-FUNCIONA.md`](COMO-FUNCIONA.md).

## No ar

Último implante registrado: 12/12/2026, 16:49 UTC, api `a51389a` e ia `31c4266` (PROGRESSO, onda 20, Fase 5).

| O quê | Desde | Detalhe |
|---|---|---|
| Coleta de chuva, maré, previsão numérica, INMET e radar | out/2026 | [`sistema/INGESTAO.md`](sistema/INGESTAO.md) |
| Chuva do ponto pela estação válida mais próxima | 30/11 | ADR 0037 |
| Teto físico na chuva canônica (V55) | 10/12 | PROGRESSO, "Validação em dia de chuva" |
| Previsão de chuva `rain_v1` (1, 3 e 6 h) | nov/2026 (onda 8) | [README da ia](https://github.com/Lucas-Pavao/projeto-mapi-ai/blob/main/README.md) |
| Alerta único por ponto, **em modo sombra** (só o ADMIN vê) | nov/2026 (onda 16) | ADR 0030; física por ponto desde 29/11 (ADR 0035) |
| Ensembles do Open-Meteo (IFS, AIFS, GEFS) gravados ao vivo | 12/12 | ADR 0040 |
| Rotas de relatórios e datasets (só ADMIN) | 05/12 | [`sistema/API.md`](sistema/API.md), seção 3.5 |

## Em teste

| O quê | Situação | Detalhe |
|---|---|---|
| `rain_v3` (chuva do ponto pela estação mais próxima) | roda em sombra ao lado do `rain_v1`; trocar pede decisão do Lucas e ADR | [`estudos/raio-rain/`](estudos/raio-rain/) |
| Onda 20, `rain_v2` (chuva de 0 a 4 h em Ibura) | teste de 2026 aberto uma vez (14/12): quantidade passou, aviso de pico falhou (0 de 129 ATENÇÃO); o que vai para a sombra é decisão do Lucas | [`estudos/rain-v2/VEREDITO-RAIN-V2.md`](estudos/rain-v2/VEREDITO-RAIN-V2.md) |
| Onda 21, chuva acumulada em Ibura | tabela de 5 anos (rota `/tabela`), acumulado ao vivo em sombra e emenda 2027 com a R-ACUM (aprovada; X e k a fechar), na main desde 14/12/2026. Host para 2027 e vigia em `estudos/chuva-acumulada/HOST-2027.md`. A tabela foi conciliada com o banco. As lacunas do feed ao vivo vêm de paradas da api de mais de 24 h, com a api no ar só em 23,8% das horas; não há defeito de código | [`estudos/chuva-acumulada/`](estudos/chuva-acumulada/), PRs api #122 a #124, ia #49 |
| Carga das rodadas avulsas do ECMWF IFS 9 km desde 03/2024 | em andamento; janela de 16 h (V58) aprovada em 13/12 | ADR 0048 |
| Regra só de chuva (R60) como alerta principal | candidata para 2027 | ADR 0038, [`estudos/validacao-2027/`](estudos/validacao-2027/) |
| ADRs 0040 a 0051 | 0040 a 0050 propostos, aguardando o ok do Lucas; 0051 aprovado em 14/12/2026, com X e k a fechar | [`adr/`](adr/) |

## Parado, e por quê

| O quê | Por quê | Detalhe |
|---|---|---|
| Radar da APAC no rain_v2 | não passou no R1.5 (POD 0,123, FAR 0,815); a R2 não começa | [`estudos/radar-r1/`](estudos/radar-r1/) |
| Satélite sobre o mar | não antecipa o aviso; só comparação | [`estudos/satelite-rain-v2/`](estudos/satelite-rain-v2/) |
| "Dia de risco" do MAPi | não venceu a climatologia; a tela mostra só o INMET | [`estudos/dia-de-risco/`](estudos/dia-de-risco/) |
| Balde genérico e modelo replicável | não passaram no critério pré-registrado | [`estudos/balde-generico/`](estudos/balde-generico/), [`estudos/modelo-replicavel/`](estudos/modelo-replicavel/) |
| Classificadores de alagamento (`xgb_v2`, `logreg_v3`, LSTM) | saíram do serviço em 21/11: treinados com rótulo sintético | README da ia, seção "Modelos" |
| Calibração da galeria por ponto | nenhum κ passou; vale a faixa | [`estudos/capacidade-galeria/`](estudos/capacidade-galeria/) |
| Pilha fora do computador do Lucas | proposta; nada sai da máquina atual sem o ok do Lucas | [`sistema/OPERACAO-2027.md`](sistema/OPERACAO-2027.md) |
| Dados de órgãos externos (drenagem, registros de alagamento, bombas) | dependem de pedidos LAI e ofícios | [`pedidos/PENDENCIAS-DE-INFORMACAO.md`](pedidos/PENDENCIAS-DE-INFORMACAO.md) |

## Próximos passos

| Quando | O quê | Fonte |
|---|---|---|
| dez/2026 (sem data marcada) | onda 20: fases 6 → 7 → 8 → 9 → 10 do rain_v2 | PROGRESSO, onda 20 |
| até 15/02/2027 (proposta) | onda 21: fechar intervalo seco, X e k, e a regra de decisão da R-ACUM | [`estudos/chuva-acumulada/PERGUNTAS-LUCAS.md`](estudos/chuva-acumulada/PERGUNTAS-LUCAS.md) |
| ~3 dias depois do implante da V58 | fim da carga das rodadas avulsas do IFS | PROGRESSO, onda 20, Fase 5 |
| antes de 15/03/2027 | fechar os números [fechar] com o orientador e congelar os 3 repositórios | [`estudos/validacao-2027/CONGELAMENTO-2027.md`](estudos/validacao-2027/CONGELAMENTO-2027.md) |
| 15/03 a 31/08/2027 [fechar] | validação do alerta na quadra chuvosa | [`estudos/validacao-2027/PRE-REGISTRO-VALIDACAO-2027.md`](estudos/validacao-2027/PRE-REGISTRO-VALIDACAO-2027.md) |
