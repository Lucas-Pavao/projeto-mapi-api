# Estudos

Cada pasta junta o pré-registro, o resultado e o relatório de uma avaliação, com um README de 5 linhas: pergunta, regra,
resultado e decisão. Os números de cada linha abaixo têm a fonte no README da pasta.

Os relatórios gerados pela ia ficam em `projeto-mapi-ai/reports/<estudo>/`, porque os scripts gravam lá. O README de cada
pasta aponta para eles. O índice do lado da ia é o
[`reports/README.md`](https://github.com/Lucas-Pavao/projeto-mapi-ai/blob/main/reports/README.md).

| Estudo | Quando | Resultado em uma linha |
|---|---|---|
| [avaliacao-f1](avaliacao-f1/) | out/2026 | H1 inconclusiva (o balde nunca transborda); levou ao desenho atual |
| [capacidade-galeria](capacidade-galeria/) | 21–23/11 | faixa por ponto adotada; nenhuma calibração passou |
| [entupimento-156](entupimento-156/) | 21–22/11 | taxas por ponto; limpeza só informa, não muda o nível |
| [perfil-chuva](perfil-chuva/) | 23/11 | prever o pico de 10 min venceu espalhar por igual |
| [indice-caixa-branca](indice-caixa-branca/) | 23/11 | a regra de 6 h ≥ 25 mm não perdeu para modelo nenhum |
| [satelite-rain-v2](satelite-rain-v2/) | 29/11 | satélite não antecipa o aviso; só comparação |
| [fisica-canais](fisica-canais/) | 29/11 | regras por ponto; no ar em modo sombra |
| [balde-generico](balde-generico/) | 30/11 | não passa; fica o modelo de cada ponto |
| [cqr-rain-v1](cqr-rain-v1/) | 28/11 | q95 cobre na média, falha na chuva forte |
| [conferencia-semanal-rain](conferencia-semanal-rain/) | 22/11 | regra de monitoramento do rain_v1 |
| [dia-de-risco](dia-de-risco/) | 22/11 | não vence a climatologia; fica só o INMET |
| [validacao-2027](validacao-2027/) | 2027 | aguardando a quadra chuvosa |
| [ibura-v0](ibura-v0/) | 05/12 | a maré prevista não melhora o aviso em Ibura |
| [modelo-replicavel](modelo-replicavel/) | 05/12 | negativo: 2 de 4 pontos |
| [raio-rain](raio-rain/) | 05/12 | a estação mais próxima vence; virou o rain_v3 |
| [suscetibilidade](suscetibilidade/) | 05/12 | descritivo; vence o HAND |
| [fuso-chuva](fuso-chuva/) | 12/12 | nenhuma fonte com relógio errado |
| [qc-pluviometros](qc-pluviometros/) | 12/12 | 89,4% das leituras OK; flags para o rain_v2 |
| [radar-r1](radar-r1/) | 13/12 | não passa; o radar para aqui |
| rain-v2 (onda 20) | em andamento | pré-registro em [`../PRE-REGISTRO-RAIN-V2.md`](../PRE-REGISTRO-RAIN-V2.md) até a onda fechar |

Estudos que só têm relatório na ia (sem pré-registro na api): alerta por regressão (onda 13), fatores de maré e limpeza,
reconstrução de 5 anos, rain_v1b e rain_v3. Estão no índice da ia.
