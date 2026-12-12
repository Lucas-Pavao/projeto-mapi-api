# Resultado — Teste de fuso das fontes de chuva

- Data: 2026-12-12. Pré-registro: `docs/PRE-REGISTRO-FUSO-CHUVA.md`, commit `a4a3b0d`, feito antes de rodar.
- Tarefa: Onda 20, fase 3. Script: `scripts/fuso-chuva/teste_fuso.py`. Saídas: `scripts/fuso-chuva/saida/braco_a.csv`
  e `braco_b.csv`.

## 1. Resultado pela regra pré-registrada

| Braço | Par | Válidos | Pico a até 20 min de zero | Veredito |
|---|---|---:|---:|---|
| B (decide o `CEMADEN` ao vivo) | mesma estação: PED × ao vivo | 21 de 28 | **21 de 21** | **CONFIRMADO** |
| A (decide a `ANA_SOAP`) | PED Alberto Maia × ANA São Lourenço da Mata II | 1 de 20 | 1 de 20 | **INCONCLUSIVO** |
| A, controle | PED Areias × PED Imbiribeira | 6 de 20 | 4 de 20 | inconclusivo |
| A, controle | PED Alberto Maia × PED Timbi | 1 de 20 | 1 de 20 | inconclusivo |

**Nenhuma fonte saiu deslocada.** Não há histórico a corrigir.

- **Braço B:** a marcação UTC−3 do feed ao vivo (PR #40) está certa no `ts_utc` gravado. Nas 21 estações válidas,
  L* = 0 e o r no pico vai de 0,826 a 0,994. Se o feed viesse em UTC e fosse tratado como UTC−3, o pico estaria em +3 h.
- **Braço A:** a `ANA_SOAP` continua sem teste de fuso por correlação. A regra conta inválido como não confirmado.
  O único evento válido (n° 9, 28/10/2026) deu L* = −10 min.

## 2. Por que o braço A não teve poder

A escolha do par está no pré-registro: a vizinha era "a PED mais próxima com dado em 2023–2026". Esse critério só
exigia uma leitura, e a estação escolhida quase não tem dado:

| Estação PED | 2023 | 2024 | 2025 | 2026 |
|---|---:|---:|---:|---:|
| 260345402A Alberto Maia (lado A do par decisório) | 52 leituras, 2,0 mm | 27, 6,5 mm | 382, 25,7 mm | 1.546, 54,5 mm |
| 260345401A Timbi | 11.556, 2.261,7 mm | 11.120, 1.556,3 mm | 2.738, 709,3 mm | 4.428, 595,0 mm |
| 261160621A Areias | 10.638, 2.162,4 mm | 8.233, 1.451,2 mm | **nenhuma** | 7.017, 1.339,4 mm |
| 261160609A Imbiribeira | 8.781, 677,9 mm | 6.601, 530,6 mm | 12.046, 1.846,2 mm | 7.721, 756,8 mm |

(fonte: `SELECT station_id, extract(year FROM ts_utc), count(*), sum(value), count(*) FILTER (WHERE value > 0) FROM
observation_current WHERE source = 'CEMADEN_PED' AND variable = 'precipitation' AND station_id IN (...) AND ts_utc >=
'2023-01-01' GROUP BY 1, 2`, `mapi_db`, 2026-12-12.)

- No par decisório, Alberto Maia tem 0,0 mm em 19 dos 20 eventos, inclusive nos eventos em que a ANA vizinha mediu de
  40 a 147 mm (eventos 1, 5, 8, 11, 13, 15, 17, 18 e 20).
- Nos controles, Imbiribeira fica com 0,0 mm em 8 eventos em que Areias, a 2,68 km, mediu de 15 a 159 mm. Areias não
  tem nenhuma leitura em 2025.

Isso é assunto do controle de qualidade da fase 4: estação calada, buraco de um ano e zeros com vizinha chovendo.

## 3. Achado fora do pré-registro: o feed ao vivo perde horas inteiras

No braço B, a chuva do feed ao vivo é cerca de metade da chuva da PED na mesma estação (por exemplo, 33,2 mm × 11,4 mm em
Areias). Isso não é diferença de valor, é falta de cobertura: nas horas que as duas fontes têm, as somas batem.

| Estação | Horas com PED | Horas com ao vivo também | PED, todas as horas (mm) | PED, horas com ao vivo (mm) | Ao vivo (mm) |
|---|---:|---:|---:|---:|---:|
| 260790101A Muribeca | 393 | 190 | 54,0 | 37,6 | 31,7 |
| 260960001A Águas Compridas | 806 | 443 | 34,6 | 15,8 | 15,6 |
| 261160610A Alto Mandu | 808 | 445 | 42,0 | 21,3 | 21,1 |
| 261160621A Areias | 811 | 445 | 33,2 | 11,4 | 11,4 |

(fonte: soma por hora de `observation_current`, `CEMADEN` × `CEMADEN_PED`, de 2026-11-08 a 2026-12-12, `mapi_db`.)

Cerca de 45% das horas não têm leitura ao vivo. Uma hipótese, sem teste: coletor parado com o computador suspenso ou
desligado (há registro de suspensão em 10/12 no PROGRESSO). Isso pesa no rain_v2: no ar, os olheiros vêm do feed ao
vivo. **Pendente:** medir as lacunas do feed ao vivo por hora do dia e cruzar com os ciclos do alerta. Não muda o
veredito do fuso.

## 4. O que fica pendente

- **ANA sem teste de fuso.** Refazer o braço A exige um pré-registro novo, com o par escolhido por cobertura (por
  exemplo, pelo menos 80% dos passos de 10 min com dado em cada evento). Isso depende do ok do Lucas, pela regra da onda.
- O controle de qualidade da fase 4 deve pegar os casos da seção 2.
