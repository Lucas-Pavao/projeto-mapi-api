# Canais do Recife: levantamento (onda 16, Fase 13)

- Data: 2026-11-29 · Pedido do Lucas: "temos que levar em conta os canais que cruzam a cidade também, faça esse levantamento".
- Fontes:
  - cadastro de macrodrenagem do ESIG (EMLURB), serviço `Emlurb/BASES_DRENAGEM_RECIFE_MA`, cidade inteira, baixado em
    29/11 por `scripts/canais/baixa_canais_esig.py`, com hashes em `docs/extratos/esig-drenagem/cidade/MANIFESTO.csv`;
  - MDT do PE3D (voo de 2016), etapa `canais` de `tools/terreno/run.sh` (`tools/terreno/canais.py`, GDAL 3.10.0 por
    digest; mosaico da onda 16, SHA-256 `100e44ae18b3…`);
  - saídas em `docs/terreno/canais/` (`SHA256SUMS`).
- Referência vertical: `cota_NR = cota_MDT + 0,821 m` (ADR 0009, emenda 1).
- Maré do Porto do Recife em 2026: 0,04 a 2,59 m NR, mediana 1,30 m, nível médio 1,28 m (tábua DHN no banco:
  `tide_tables` id 1 e `hour_data`, 704 extremos). Pela referência vertical, a preamar máxima fica a 1,77 m no MDT.

## 1. O que o cadastro traz

| Camada | Registros | Campos úteis (preenchidos) |
|---|---|---|
| Canais | 99 (129,1 km) | largura média (96), profundidade média (83), declividade (99), vazão de projeto `VAZAO` (97) |
| Trechos | 279 | largura (260), profundidade (170), revestimento (277), seção (277), estado de conservação (267), tipo de limpeza (266), observações (216) |
| Rios e riachos | 12 | nome e eixo (Capibaribe, Beberibe, Tejipió, Jiquiá, Jordão e outros) |
| Bacias | 5 | Capibaribe, Beberibe, Tejipió, Paratibe e Jaboatão, com área |

O cadastro não traz bombas. Traz comporta em 2 trechos, ambos no Canal Derby–Tacaruna. A literatura dá as bombas da Av.
Recife (3, com 3 m³/s no total) e do Derby–Tacaruna (6, de 1 m³/s); ver `docs/extratos/bombas-comportas.md` (atualizado em
29/11, emenda 4 do pré-registro).

## 2. A cidade por bacia (trechos, com o leito medido no MDT)

| Bacia | Canais | Trechos | km | Leito abaixo da preamar máx. | Leito abaixo do nível médio | "Ocorrem inundações" | Conservação ruim | Lixo | Coberto |
|---|---|---|---|---|---|---|---|---|---|
| Tejipió | 35 | 89 | 54,3 | 35 | 14 | 24 | 21 | 28 | 9 |
| Beberibe | 30 | 89 | 34,8 | 27 | 15 | 8 | 9 | 34 | 7 |
| Capibaribe | 19 | 61 | 22,8 | 17 | 8 | 6 | 15 | 20 | 5 |
| Braço Morto do Capibaribe | 9 | 27 | 9,7 | 24 | 6 | 2 | 9 | 18 | 0 |
| Jaboatão | 6 | 13 | 7,6 | 0 | 0 | 0 | 6 | 3 | 0 |
| **Total** | **99** | **279** | **129,1** | **103** | **43** | **40** | **60** | **103** | **21** |

O "leito" é a menor cota no MDT a até meia largura do eixo. Sobre água, o LiDAR devolve a superfície da água no dia do voo,
não o fundo dragado. Em 103 trechos (37%), a preamar alcança essa cota. Sem comporta ou bomba, a água desses canais sobe
com a maré e freia a saída das galerias que despejam neles.

## 3. Os pontos críticos e o canal mais próximo

| Ponto | Canal ou rio | Distância | Cota da rua (MDT) | Margem do canal (MDT) | Rua − margem | Leito (NR) | Vazão de projeto | Conservação e observação |
|---|---|---|---|---|---|---|---|---|
| Ibura | Canal Cabeceira do Aeroporto / Av. Recife, trecho A | **13 m** | 1,31 m | 1,36 m | **−0,05 m** | 1,73 m (abaixo da preamar) | 2,55 m³/s | regular; parte coberta; 1 m de largura |
| Derby | Canal Derby–Tacaruna, trecho B | **24 m** | 2,38 m | 1,28 m | +1,10 m | 0,99 m (abaixo do nível médio) | sem dado | bom; comportas nos trechos A e E; fim assoreado; "ocorrem inundações" no C |
| CIn | Canal do Cavouco, trecho D / Canal do ITEP, trecho A | 231 m / 311 m | 7,68 m | 5,96 m / 7,46 m | +1,73 / +0,22 m | 6,25 / 7,74 m (sem maré) | 25 / 0,88 m³/s | ITEP: assoreado e com vegetação |
| Mascarenhas | Canal da Malária, trecho E | 497 m | 2,20 m | 1,60 m | +0,60 m | 1,43 m (abaixo da preamar) | 26 m³/s | ruim; sem revestimento; casas nas margens; "ocorrem inundações" |
| Jaboatão | fora do cadastro (Rio Duas Unas, fora do Recife) | — | — | — | — | — | — | — |

## 4. Leitura

- **Ibura:** a rua fica 5 cm abaixo da margem de um canal estreito (1 m no trecho A, 2,55 m³/s). A rua (1,31 m) também fica
  abaixo da preamar máxima (1,77 m no MDT). Sem comporta, toda preamar de sizígia passaria por cima da avenida; como isso não
  acontece, a saída do canal é controlada (o ADR 0009 já registrava bombas na Av. Recife; o cadastro não as tem). O
  mecanismo provável de alagamento é chuva com a maré alta: a saída fecha, o canal enche e transborda na avenida. O balde de
  hoje não tem esse caminho.
- **Derby:** é o que a Fase 3 já dizia. O fundo da bacia do ponto é o canal, a rua fica 1,10 m acima da margem e o canal é
  de maré, com comportas. Com o canal modelado, o ponto pode sair da revisão.
- **CIn:** os canais ficam longe e baixos, e a maré não chega. O alagamento ali é da drenagem local (seção 5.3 do desenho).
- **Mascarenhas:** o canal fica a 497 m. O efeito vem pela saída da galeria (refluxo já no nível), não por transbordo.
- **Lacunas:** bombas (nenhuma no cadastro; capacidade achada na literatura, sem a cota em que ligam); comporta só no Derby; cota do lançamento de cada galeria no canal (pedido 06);
  bacia de contribuição de cada canal (não está no cadastro; sai do MDT).
