# Pré-registro — Teste de fuso das fontes de chuva

- Data: 2026-12-12. **Commitado antes de rodar** o `scripts/fuso-chuva/teste_fuso.py` em dados reais. O script só foi
  testado com séries sintéticas, para conferir o sinal do deslocamento.
- Tarefa: Onda 20, fase 3 (PROGRESSO.md). Branch `onda20/fuso-chuva`.
- Decisores: Claude (autor), Lucas (pedido de 12/12/2026).

## 1. Pergunta

O carimbo de hora que o MAPi grava para cada fonte de chuva está certo?

Motivo:
- A documentação do Cemaden diz que os dados vêm em UTC.
- O MAPi declara `CEMADEN` (feed ao vivo pelo endpoint `/cemaden/` da APAC) como America/Recife, isto é, UTC−3 (PR #40;
  teste B de 2026-10-10 em `source_registry.note`).
- `CEMADEN_PED` está declarado como UTC, e `ANA_SOAP` como America/Recife.

Um erro de 3 h destrói a vantagem dos pluviômetros "olheiros" do rain_v2.

O teste olha o `ts_utc` gravado, isto é, depois da conversão que o MAPi faz a partir do fuso declarado.

## 2. O que dá para testar

Levantamento feito antes de escrever este documento, sem olhar nenhuma correlação:

| Fonte | Série de 10 min no banco | Período | Entra? |
|---|---|---|---|
| `CEMADEN_PED` | sim: blocos de 10 a 60 min com início e fim | 2013-09-09 a hoje; 47 estações | sim (referência) |
| `ANA_SOAP` | sim: blocos de 15 min (`PT15M`) | 2021 a 2026-11-08; 4 estações | sim, braço A |
| `CEMADEN` (ao vivo, inclui as estações rotuladas `[APAC]`) | sim: bloco de 10 min com chuva e de 60 min seco, carimbo no fim, alinhado em 10 min | desde 2026-11-08; 55 estações | sim, braço B |
| APAC, série própria de 10 min | **não**: só o total diário (`APAC_HIST_DIARIO`); `APAC_METEO24H` não tem leitura aceita | — | não |
| INMET, estação automática do Recife | **não há no banco** | — | não |

(fonte: `SELECT source, variable, resolution, count(*), count(DISTINCT station_id), min(ts_utc), max(ts_utc) FROM
observation_current WHERE variable ILIKE 'precip%' GROUP BY 1, 2, 3`, banco `mapi_db`, 2026-12-12.)

As estações `[APAC]` do feed ao vivo usam o código do Cemaden. Por exemplo, `260790101A` aparece como "[APAC] Muribeca"
no feed ao vivo e como "Muribeca" na PED. Por isso, o "Cemaden × APAC" a 10 min só existe como feed ao vivo × PED, que é
o braço B.

## 3. Braço A — 20 eventos de 2023 a 2026 (decide `ANA_SOAP` contra `CEMADEN_PED`)

### 3.1 Eventos

Escolhidos só pela série do ponto de Ibura pela estação mais próxima (ADR 0037, `MAIS_PROXIMA`), com
`scripts/fuso-chuva/eventos.py`:

- **Série:** `projeto-mapi-ai/data/chuva_ponto/MAIS_PROXIMA/serie10min_AV_RECIFE_IBURA.csv.gz`, commit `b25d721` do
  projeto-mapi-ai, sha256 `c3aebd35d51a85da6db42d8db3f11ecec206d3b9e2db806d9146662d38dba2a2`.
- **Período:** passos com fim depois de 2023-01-01 00:00 UTC e até 2026-11-01 00:00 UTC.
- **Episódio:** passos com chuva. Dois trechos separados por menos de 60 min sem chuva (ou vazios) formam um episódio.
- **Pico:** o maior valor de 10 min entre os passos que não vêm de bloco longo espalhado (`long_block = 0`).
- **Ordem:** pico (maior primeiro), depois a maior soma móvel de 60 min, depois o início. Ficam os 20 primeiros. De
  1.983 episódios, 1.241 têm passo fora de bloco longo.

| n | Início (UTC) | Fim (UTC) | Pico 10 min (mm) | Pico em (UTC) | Estação do pico | Máx. 60 min (mm) | Total (mm) |
|---|---|---|---:|---|---|---:|---:|
| 1 | 2024-02-16 02:10 | 2024-02-16 11:00 | 14,2 | 2024-02-16 04:30 | 261160621A (0,70 km) | 27,6 | 59,8 |
| 2 | 2024-03-26 06:10 | 2024-03-26 06:40 | 12,6 | 2024-03-26 06:20 | 261160621A (0,70 km) | 17,0 | 17,0 |
| 3 | 2024-01-01 05:20 | 2024-01-01 06:50 | 12,4 | 2024-01-01 06:00 | 261160621A (0,70 km) | 27,3 | 28,8 |
| 4 | 2024-05-06 20:20 | 2024-05-06 23:00 | 11,8 | 2024-05-06 21:20 | 261160621A (0,70 km) | 38,6 | 44,8 |
| 5 | 2023-04-26 03:20 | 2023-04-26 08:40 | 11,4 | 2023-04-26 04:10 | 261160621A (0,70 km) | 35,7 | 51,4 |
| 6 | 2023-02-06 07:20 | 2023-02-06 16:20 | 11,2 | 2023-02-06 08:50 | 261160621A (0,70 km) | 35,2 | 88,6 |
| 7 | 2026-09-05 21:40 | 2026-09-06 07:20 | 11,0 | 2026-09-06 06:20 | 261160621A (0,70 km) | 50,8 | 68,4 |
| 8 | 2026-04-23 19:40 | 2026-04-24 01:50 | 10,6 | 2026-04-23 23:20 | 261160621A (0,70 km) | 33,2 | 85,8 |
| 9 | 2026-10-28 13:40 | 2026-10-28 14:40 | 9,8 | 2026-10-28 14:30 | 261160621A (0,70 km) | 15,0 | 15,0 |
| 10 | 2025-03-28 11:10 | 2025-03-28 12:40 | 9,8 | 2025-03-28 12:10 | 261160617A (4,53 km) | 13,6 | 14,1 |
| 11 | 2026-05-01 03:40 | 2026-05-01 22:40 | 9,2 | 2026-05-01 14:40 | 261160621A (0,70 km) | 41,2 | 160,2 |
| 12 | 2024-04-26 03:20 | 2024-04-26 06:00 | 9,0 | 2024-04-26 04:20 | 261160621A (0,70 km) | 15,0 | 22,0 |
| 13 | 2025-01-28 00:10 | 2025-01-28 08:50 | 8,8 | 2025-01-28 05:10 | 261160606G (2,76 km) | 29,0 | 72,6 |
| 14 | 2025-01-26 23:10 | 2025-01-27 01:20 | 8,4 | 2025-01-27 00:10 | 261160606G (2,76 km) | 16,7 | 17,0 |
| 15 | 2025-01-29 14:10 | 2025-01-29 17:50 | 8,4 | 2025-01-29 17:20 | 261160606G (2,76 km) | 16,6 | 34,6 |
| 16 | 2026-03-26 05:40 | 2026-03-26 08:00 | 8,3 | 2026-03-26 06:20 | 261160609A (2,05 km) | 29,1 | 35,3 |
| 17 | 2023-06-29 20:20 | 2023-06-30 12:40 | 8,2 | 2023-06-30 10:50 | 261160621A (0,70 km) | 35,6 | 95,8 |
| 18 | 2023-04-09 00:20 | 2023-04-09 10:30 | 8,2 | 2023-04-09 09:10 | 261160621A (0,70 km) | 33,8 | 74,0 |
| 19 | 2026-05-25 00:40 | 2026-05-25 05:30 | 8,2 | 2026-05-25 05:10 | 261160621A (0,70 km) | 12,2 | 17,2 |
| 20 | 2023-05-24 00:20 | 2023-05-24 14:20 | 8,0 | 2023-05-24 09:00 | 261160621A (0,70 km) | 20,4 | 96,8 |

(fonte: `scripts/fuso-chuva/saida/eventos.csv`.)

### 3.2 Pares

- **Decisório:** ANA `39187800` São Lourenço da Mata II × PED `260345402A` Alberto Maia, a 4,6 km.
  - A vizinha é a estação PED mais próxima com dado em 2023–2026, até 10 km.
  - A ANA `39370100` Engenho Maranhão fica de fora: a PED mais próxima dela está a 29 km.
  - As outras estações da ANA ficam a mais de 40 km de Ibura.
- **Controles, que não decidem** (mesma fonte dos dois lados, então o deslocamento real é zero por construção). Eles
  medem quanto o método acerta o zero a essa distância:
  - PED `261160621A` Areias × PED `261160609A` Imbiribeira, a 2,68 km, perto de Ibura;
  - PED `260345402A` Alberto Maia × PED `260345401A` Timbi, a 1,29 km, perto da estação da ANA.

(fonte das distâncias: haversine sobre `station.lat`/`station.lon`, banco `mapi_db`, 2026-12-12.)

### 3.3 Série de 10 min

- **Leituras:** `observation_current`, sem as que passam do teto físico da V55 (taxa do bloco acima de 300 mm/h, com
  janela mínima de 10 min). Não entra nenhuma outra checagem de qualidade: o controle de qualidade é a fase 4.
- **Espalhamento:** cada bloco é espalhado por igual em sub-passos de 5 min entre o início e o fim, e os sub-passos são
  somados em passos de 10 min (fim do passo em :00, :10…). Bloco sem início, ou com início igual ao fim, vale como
  bloco de 10 min.
- **Lacunas:** passo que nenhum bloco cobre fica como lacuna, nunca zero.

### 3.4 Correlação cruzada

- **Janela:** do início do evento − 3 h ao fim + 3 h, em passos de 10 min.
- **Deslocamentos:** L de −240 a +240 min, de 10 em 10 min. A é a referência (PED) e B a fonte testada.
- **r(L):** Pearson entre A(t) e B(t + L), nos passos da janela em que os dois existem, com pelo menos 12 pares.
- **Pico:** L* é o L de maior r. Em caso de empate, vale o menor |L|. L* > 0 quer dizer que o carimbo de B vem L* min
  depois do de A para a mesma chuva.
- **Evento válido para o par:** A e B com pelo menos 2,0 mm e 3 passos com chuva na janela, e r(L*) ≥ 0,3. Os outros
  são inválidos.

### 3.5 Regra de decisão (escrita antes de rodar)

- **Confirmado:** |L*| ≤ 20 min em **pelo menos 15 dos 20 eventos**. Evento inválido conta como não confirmado.
- **Deslocado:** |L* − h| ≤ 30 min, com o mesmo h ∈ {−3, −2, −1, +1, +2, +3} h, em pelo menos 10 dos 20 eventos.
  Nesse caso, **parar e avisar o Lucas** antes de corrigir qualquer histórico.
- **Inconclusivo:** nenhum dos dois. Não vale como confirmação.
- **Controles:** o resultado relata a mesma contagem. Se um controle não chegar a 15 de 20, o método perde poder
  àquela distância. Isso entra no resultado, mas não muda a regra.

## 4. Braço B — a mesma estação nas duas fontes do Cemaden (decide `CEMADEN` ao vivo)

### 4.1 Período e estações

- **Período:** de 2026-11-08 00:00 UTC a 2026-12-12 00:00 UTC, fixado aqui.
- **Estações:** os códigos que aparecem no `CEMADEN` ao vivo e existem em `station` da PED. São 28 com leitura de
  chuva nas duas fontes (consulta de 2026-12-12), incluindo as rotuladas `[APAC]`.

### 4.2 Série e correlação

- A série de 10 min segue a mesma regra da seção 3.3.
- A janela é o período inteiro, com os mesmos L de −4 h a +4 h. A é a PED e B o feed ao vivo.
- Estação válida segue a mesma regra da seção 3.4: 2,0 mm, 3 passos e r(L*) ≥ 0,3.

### 4.3 O que se espera

- Se a marcação UTC−3 do feed ao vivo estiver certa, L* = 0.
- Se o feed ao vivo vier em UTC e o MAPi o tratar como UTC−3, o carimbo gravado fica 3 h depois: L* = +3 h.

### 4.4 Regra de decisão (escrita antes de rodar)

- **Sem poder:** menos de 8 estações válidas dá **inconclusivo**.
- **Confirmado:** |L*| ≤ 20 min em pelo menos 75% das estações válidas. É a mesma proporção de 15 em 20.
- **Deslocado:** |L* − h| ≤ 30 min, com o mesmo h da seção 3.5, em pelo menos 50% das válidas. Nesse caso, parar e
  avisar o Lucas.
- **Inconclusivo:** nenhum dos dois.

## 5. O que este teste não faz

- Não grava nada no banco. O script só lê (`COPY ... TO STDOUT`).
- Não corrige histórico. Se alguma fonte sair deslocada, a correção vira pedido ao Lucas, com ADR.
- Não testa a APAC nem o INMET em 2023–2026: não há série de 10 min deles no banco (seção 2).

## 6. Saídas

- Script: `scripts/fuso-chuva/teste_fuso.py`.
- Resultados: `scripts/fuso-chuva/saida/braco_a.csv` (um par por evento) e `braco_b.csv` (uma estação por linha).
- Relatório: `docs/estudos/fuso-chuva/RESULTADO-FUSO-CHUVA.md`.
