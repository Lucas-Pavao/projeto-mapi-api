# Pré-registro — Teste de fuso da ANA, com o par escolhido por cobertura

- Data: 2026-12-12. **Commitado antes de rodar** a etapa `teste` de `scripts/fuso-chuva/teste_fuso_ana.py`. A etapa
  `eventos` só lê a estação de referência e não olha a ANA.
- Tarefa: Onda 20, fase 3, braço A refeito com ok do Lucas (12/12/2026). Branch `onda20/fuso-chuva`.
- Decisores: Claude (autor), Lucas.
- **Não altera** `docs/estudos/fuso-chuva/PRE-REGISTRO-FUSO-CHUVA.md`. O braço A de lá fica inconclusivo, como saiu
  (`docs/estudos/fuso-chuva/RESULTADO-FUSO-CHUVA.md`). Este é um teste novo, com o mesmo método e a mesma regra.

## 1. Por que um teste novo

No primeiro braço A, a vizinha da ANA era "a PED mais próxima com algum dado em 2023–2026". A estação escolhida,
Alberto Maia, cobre 4,4% do período, e 19 dos 20 eventos ficaram inválidos. Além disso, os eventos eram de Ibura, a
17 km da ANA, e podiam não chover no par.

## 2. O que muda em relação ao primeiro braço A

| Item | Primeiro braço A | Este teste |
|---|---|---|
| Fonte testada | ANA `39187800` São Lourenço da Mata II | a mesma |
| Vizinha PED (referência) | a mais próxima com algum dado: Alberto Maia (4,6 km) | **a mais próxima a até 10 km com pelo menos 80% de cobertura em 2023–2026**: Jardim Primavera `260345404A` (6,2 km, 94,5%) |
| Eventos | os 20 mais fortes de Ibura (série `MAIS_PROXIMA`) | os 20 mais fortes **na estação de referência** (regra na seção 3) |
| Controles | dois pares PED × PED | Jardim Primavera × Convento Carmelo `260345401G` (1,16 km, 98,3%) e Jardim Primavera × Nova Descoberta `261160605A` (7,83 km, 89,9%, distância parecida com a do par decisório) |
| Série, correlação, validade e regra | seções 3.3 a 3.5 do primeiro pré-registro | **iguais** (o mesmo código: `teste_fuso.py`) |

- **Cobertura** = soma das durações dos blocos da PED (do início ao fim do bloco) dentro de
  [2023-01-01, 2026-11-01), dividida pela duração do período.
- A ANA `39187800` cobre 91,4% do mesmo período, com blocos de 15 min.
- Candidatas a até 10 km da ANA, com a cobertura de cada uma: Alberto Maia 4,4%, Timbi 65,7%, **Jardim Primavera 94,5%**,
  Vila da Fábrica 55,6%, Convento Carmelo 98,3%, Bairro dos Estados 4,2%, Várzea 20,6%, Brega e Chique 89,8%,
  Barreira 71,5%, Curado 4 31,7%.

(fonte: `mapi_db`, 2026-12-12. Cobertura da PED:
`SELECT sum(extract(epoch FROM least(ts_utc, '2026-11-01') - greatest(interval_start_utc, '2023-01-01'))) /
extract(epoch FROM timestamptz '2026-11-01' - timestamptz '2023-01-01') FROM observation_current WHERE source =
'CEMADEN_PED' AND station_id = ? AND variable = 'precipitation' AND ts_utc > '2023-01-01' AND interval_start_utc <
'2026-11-01'`. Cobertura da ANA: número de blocos `PT15M` × 900 s, dividido pela duração do período. Distâncias:
haversine sobre `station.lat` e `station.lon`.)

## 3. Eventos

`teste_fuso_ana.py eventos`, só com a série de 10 min de Jardim Primavera (mesmo espalhamento do `teste_fuso.py`):

- **Período:** passos com fim em (2023-01-01 00:00, 2026-11-01 00:00] UTC.
- **Episódio:** dois trechos de chuva separados por menos de 60 min formam um episódio só.
- **Pico:** o maior valor de 10 min entre os passos que vêm de bloco de até 10 min.
- **Ordem:** pico, depois a maior soma móvel de 60 min, depois o início. Ficam os 20 primeiros. De 2.251 episódios,
  1.375 têm passo de bloco curto.

| n | Início (UTC) | Fim (UTC) | Pico 10 min (mm) | Pico em (UTC) | Máx. 60 min (mm) | Total (mm) |
|---|---|---|---:|---|---:|---:|
| 1 | 2026-10-06 05:50 | 2026-10-06 06:30 | 17,1 | 2026-10-06 06:20 | 21,0 | 21,0 |
| 2 | 2023-07-13 19:40 | 2023-07-13 19:50 | 15,4 | 2023-07-13 19:50 | 15,4 | 15,4 |
| 3 | 2024-03-14 11:50 | 2024-03-14 17:10 | 14,9 | 2024-03-14 12:10 | 19,3 | 39,2 |
| 4 | 2024-02-27 14:50 | 2024-02-27 19:40 | 13,2 | 2024-02-27 16:30 | 20,3 | 23,9 |
| 5 | 2024-06-07 19:50 | 2024-06-07 22:40 | 11,6 | 2024-06-07 21:30 | 24,0 | 28,3 |
| 6 | 2023-02-23 01:50 | 2023-02-23 06:40 | 10,9 | 2023-02-23 03:10 | 17,2 | 24,5 |
| 7 | 2023-02-04 20:50 | 2023-02-05 03:00 | 10,8 | 2023-02-05 00:10 | 19,4 | 31,3 |
| 8 | 2024-06-14 17:50 | 2024-06-15 15:50 | 10,8 | 2024-06-14 22:40 | 21,6 | 117,8 |
| 9 | 2023-05-24 05:50 | 2023-05-24 15:10 | 10,8 | 2023-05-24 09:10 | 26,4 | 86,5 |
| 10 | 2026-04-08 10:50 | 2026-04-08 14:50 | 10,4 | 2026-04-08 12:50 | 38,6 | 66,2 |
| 11 | 2025-04-02 05:50 | 2025-04-02 06:30 | 10,0 | 2025-04-02 06:20 | 10,8 | 10,8 |
| 12 | 2025-01-28 02:50 | 2025-01-28 09:30 | 10,0 | 2025-01-28 04:30 | 26,9 | 52,7 |
| 13 | 2024-02-09 04:50 | 2024-02-09 06:10 | 9,8 | 2024-02-09 05:40 | 10,5 | 10,6 |
| 14 | 2023-03-21 07:50 | 2023-03-21 16:10 | 9,6 | 2023-03-21 08:50 | 17,2 | 30,5 |
| 15 | 2024-03-25 18:50 | 2024-03-25 21:00 | 9,6 | 2024-03-25 20:00 | 12,2 | 13,7 |
| 16 | 2026-03-26 05:50 | 2026-03-26 08:30 | 9,5 | 2026-03-26 06:50 | 22,6 | 23,6 |
| 17 | 2026-05-04 22:50 | 2026-05-05 08:50 | 9,5 | 2026-05-05 05:20 | 27,1 | 64,8 |
| 18 | 2026-05-01 03:50 | 2026-05-01 18:30 | 9,3 | 2026-05-01 14:30 | 33,7 | 151,6 |
| 19 | 2026-02-14 07:50 | 2026-02-14 12:10 | 9,0 | 2026-02-14 11:00 | 15,3 | 17,9 |
| 20 | 2024-02-16 02:50 | 2024-02-16 10:30 | 8,9 | 2024-02-16 04:40 | 35,6 | 56,2 |

(fonte: `scripts/fuso-chuva/saida/eventos_ana.csv`.)

## 4. Regra de decisão (igual à do primeiro pré-registro, seção 3.5)

- **Confirmado:** |L*| ≤ 20 min em pelo menos 15 dos 20 eventos. Evento inválido conta como não confirmado.
- **Deslocado:** |L* − h| ≤ 30 min, com o mesmo h ∈ {−3, −2, −1, +1, +2, +3} h, em pelo menos 10 dos 20. Nesse caso,
  **parar e avisar o Lucas** antes de corrigir qualquer histórico.
- **Inconclusivo:** nenhum dos dois.
- **Controles:** são relatados e não decidem.

O que se espera: a ANA está declarada como America/Recife (verificada em 2026-10-11, F2-DADOS-10). Se a declaração
estiver certa, L* = 0. Se a ANA vier em UTC e for tratada como UTC−3, o carimbo gravado fica 3 h depois: L* = +3 h.

## 5. Saídas

- `scripts/fuso-chuva/saida/braco_a2.csv`.
- Resultado: seção nova em `docs/estudos/fuso-chuva/RESULTADO-FUSO-CHUVA.md`.
