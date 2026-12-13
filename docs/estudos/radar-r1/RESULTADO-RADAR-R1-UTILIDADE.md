# Resultado — radar da APAC, R1.5: teste de utilidade

- Pré-registro: `docs/estudos/radar-r1/PRE-REGISTRO-RADAR-R1-UTILIDADE.md`, aprovado pelo Lucas e fixado no commit 86897f6 antes da rodada.
- Rodada: 2026-12-13, no computador do Lucas, com o mapi-db e o volume `radar-apac`.
- Saída: `projeto-mapi-ai/reports/radar/utilidade_r1.json`. Blocos da PED: `data/radar/utilidade_r1_blocos.csv.gz`, com
  18.583 blocos e SHA-256 `cc7405fc…2b8a51`. Commit da ia: 39bd01b.

## Veredito: **NAO_PASSA**

Pela regra R1.6 do plano, o radar para aqui: não entra nem na extrapolação, e a R2 não começa.

| Item (3 × 3, máscara dos dias secos) | Exigido | Resultado | Situação |
|---|---|---:|---|
| Spearman | ≥ 0,4, com IC acima de 0 | 0,539 (IC 0,187 a 0,645) | ok |
| Amostra | ≥ 30 pares em ≥ 5 eventos | 122 pares em 8 eventos | ok |
| POD em 5 mm/h | ≥ 0,5 | 0,123 (15 acertos, 107 perdidos) | **falha** |
| FAR em 5 mm/h | ≤ 0,5 | 0,815 (66 falsos) | **falha** |

## Dados

- 4.089 imagens, 12 eventos e 10.085 pares lidos (estação × 10 min).
- 396 pares caíram em cinza. 483 pares ficaram sem valor no 3 × 3 e 737 no pixel.
- Máscaras:
  - a da onda 16: 0 pixels, vazia como antes;
  - a dos dias secos: 1.447 pixels, com 20 dias secos e 2.477 imagens.
- Todos os pares ficam a menos de 100 km do radar.

## Relato (não entra no veredito)

| Leitura | Pares | POD | FAR | Spearman | Razão de volume |
|---|---:|---:|---:|---:|---:|
| 3 × 3, máscara dos dias secos (critério) | 9.602 | 0,123 | 0,815 | 0,539 | 0,567 |
| Pixel, máscara dos dias secos | 9.348 | 0,042 | 0,828 | 0,471 | 0,227 |
| 3 × 3, máscara da onda 16 | 10.011 | 0,138 | 0,804 | 0,537 | 0,580 |
| Pixel, máscara da onda 16 | 9.689 | 0,055 | 0,781 | 0,473 | 0,231 |

## Leitura

- O radar acompanha a chuva medida: o Spearman é de 0,54.
- Mas ele não marca a chuva forte no lugar certo. Ele perde 88% dos 10 min com ≥ 5 mm/h, e 4 em cada 5 avisos de ≥ 5 mm/h
  são falsos.
- Na vizinhança, o radar mostra cerca de metade do volume medido (0,57).
- Isso confirma o negativo da onda 16, agora com 12 eventos.
- Frase para a apresentação, a mesma da onda 16: "a leitura da imagem do radar da APAC (legenda inferida e
  georreferência) não reproduz os pluviômetros". Não dizer "o radar não vê a chuva".
- O que reabriria o teste: a tabela de cores e a geometria da APAC (pedido 10), ou o arquivo em dBZ.
