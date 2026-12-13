# Catálogo de eventos datados — Av. Recife, Dois Rios e Dom Hélder (Ibura), onda 18

- Data: 2026-12-05.
- **Origem:** tabela do relatório de pesquisa colado pelo Lucas em 05/12 ("MAPi – Ibura (Av. Recife): o que falta…"). As
  fontes primárias (Folha PE, Prefeitura, agregadores) **não foram abertas aqui**. A coluna "confiabilidade" é a do relatório.
- **Uso:** estudo de caso e escada de antecedência. **Não é rótulo de treino.** O rótulo do MAPi continua sendo o da Defesa
  Civil (CKAN, só "alagamento"), pela regra do pipeline. Os eventos de 2025 e 2026 ficam fora da janela do rótulo
  (até 25/06/2024).
- Chuva medida e maré vêm de `projeto-mapi-ai/reports/ibura_v0/escada.json` (série `MAIS_PROXIMA` de Ibura e tábua DHN do
  Porto do Recife). A hora de referência é aproximada, tirada do período citado.

| Data | Período | Local | Confiabilidade (relatório) | Chuva 24 h antes, medida (mm) | Preamar próxima (tábua DHN) | Mecanismo provável |
|---|---|---|---|---|---|---|
| 11/04/2021 | manhã | Av. Recife (Ipsep, entrada do Ibura) | verificado (Folha PE) | fora da série (começa em 01/09/2021) | — | — |
| 25/05/2022 | tarde | Av. Recife × Dom Hélder | verificado (Folha PE) | 153,4 | 12:47, 2,10 m | chuva longa |
| 28/05/2022 | dia | Ibura (218 mm, APAC) | verificado | 211,6 | 02:24 2,10 m; 14:47 2,20 m | chuva extrema (Onda de Leste) |
| 11/07/2022 | manhã | Av. Recife (Ipsep) | verificado; pane nas 3 bombas | **0,6** | 01:26 2,10 m; 14:02 2,20 m | **falha de bombeamento** |
| 06/02/2025 | manhã | Dois Rios; Av. Recife nº ~2240 | verificado (Folha PE) | 132,1 | 05/02 22:02 1,87 m; 10:34 1,77 m | chuva longa, maré baixa |
| 15/05/2025 | dia | Av. Dom Hélder | verificado (Prefeitura) | 79,6 | 05:14, 2,15 m | chuva da noite |
| 24/04/2026 | manhã (pico de maré às 10h06 na notícia) | Av. Recife | parcialmente verificado | **92,0** | **10:16, 1,86 m** | chuva da noite + maré comum |
| 26/06/2026 (ano inferido) | — | Av. Dois Rios | incerto | 36,7 | 01:25 1,91 m; 13:47 1,89 m | abaixo da regra de 25 mm/6 h |
| 23/07/2026 (ano inferido) | madrugada | Dois Rios; Dom Hélder → Av. Recife | incerto | 48,4 | 22/07 22:51, 1,72 m | chuva da noite |

## Correções ao relatório colado

1. **24/04/2026 não é alagamento "sem chuva".** A estação Cemaden mais próxima (Areias, 0,70 km) mediu 92,0 mm nas 24 h
   anteriores, com 33,2 mm no pior intervalo de 60 min (23/04 à noite). A preamar das 10h16 foi de 1,86 m, que fica **abaixo
   da mediana** da preamar diária máxima (2,10 m, tábua DHN 2021–2026). A hora da tábua bate com a da notícia (10h06).
2. **O único dia seco é 11/07/2022**, com maré comum. A causa citada é a pane das bombas, não a maré.
3. **1,86 m não serve de limiar para um alerta "só maré":** 82,3% dos dias passam disso (223 dias por ano em Ibura com tempo
   seco).

## Classe por mecanismo (para o relatório de 2027)

- `chuva`: 25/05/2022, 28/05/2022, 06/02/2025, 15/05/2025, 23/07/2026.
- `chuva + maré`: 24/04/2026 (a maré comum pode ter atrasado o esvaziamento; não dá para separar).
- `bomba`: 11/07/2022.
- `maré só`: nenhum caso no catálogo.
