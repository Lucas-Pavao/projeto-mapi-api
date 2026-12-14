# Onda 21, fase 2 — conciliação da tabela de 5 anos com a fase 0

- Data: 2026-12-14. Rota: `GET /api/analise/eventos-chuva/tabela` (branch `onda21/tabela-chuva`).
- Pedido: chamar a rota para Ibura no período da fase 0 (01/09/2021 a 16/11/2026 17:00 UTC), com `dryGapHours=3` e
  `minEventMm=0.2`, comparar com a fase 0 e explicar cada diferença acima de 5%.
- Diferença esperada: a fase 0 usa o QC da onda 20 (ADRs 0041 a 0047); a série da API não usa (opção B do ADR 0041).

## Como a conciliação roda

O banco fica no notebook do Lucas. A rota nova ainda não está no ar, e subir a API do branch ao lado do stack mexeria no
que roda. Por isso a conciliação roda o **serviço da rota** (`RainTableServiceImpl`, com a composição de 10 min, o
detector e o cálculo) sobre o que a rota leria do banco:

1. `scripts/onda21/extrair.sh` (só leitura) tira do `mapi-db` a série `point_rain_hourly_mp` de Ibura, os blocos de 10 min
   de `canonical_rain_block_v` e a checagem do mês, com as mesmas consultas dos repositórios.
2. `RainTableConciliacaoTest` (`-Dconciliacao.dir=<pasta>`) troca só os repositórios por leitores desses arquivos e grava
   `tabela_ibura_gap{3,6,12}.json`.
3. `scripts/onda21/conciliar.py` compara com `projeto-mapi-ai/analysis/chuva-acumulada/saida/`.

## 1. Ensaio sem o banco: o efeito do QC isolado

Mesmo arquivo da PED, mesmo método (MAIS_PROXIMA pelas funções do rain_v2), só **sem** o QC
(`projeto-mapi-ai/analysis/chuva-acumulada/ensaio_sem_qc.py`). Passa pelo serviço da rota como no passo 2. Série:
sha256 `38aa28dc…`; tabela: `13a07b1c…`. Tabela completa: `conciliacao-ensaio-sem-qc.csv` (cortes da API, 0,2/5,03/25,15)
e `conciliacao-ensaio-sem-qc-corte5.csv` (cortes da fase 0, 0,2/5/25,15).

29 de 77 números passam de 5%. Os que importam:

| Número | Fase 0 (com QC) | Rota (sem QC) | Diferença | Causa |
|---|---:|---:|---:|---|
| Horas válidas | 95,8% | 99,7% | +4,1% | o QC invalida a janela da hora que tem leitura fora do alvo |
| Imbiribeira, % das horas | 17,0 | 25,7 | +51% | sem QC, a Imbiribeira entra nas horas em que o QC a tira (zeros com vizinha chovendo, ADR 0046) |
| Lagoa Encantada, % das horas | 8,1 | 3,6 | −56% | é ela que entra no lugar da Imbiribeira quando o QC age |
| Horas médias por ano | 104,0 | 88,5 | −15% | −10% pelo QC (com o corte 5 nos dois) e o resto pelo corte 5,03 da API, que manda para "fraca" as horas de 5,0 mm |
| Eventos que chegam a 40 mm por ano | 11,6 | 10,6 | −9% | 4% pelo denominador (5,20 contra 4,99 anos válidos) e o resto pelos zeros da Imbiribeira, que cortam a soma |
| ... desses, % que chegam a 80 | 34% | 38% | +11% | 55 eventos contra 58, e 21 chegam a 80 contra 20: a fração sobe com poucos eventos de diferença |
| Horas de 50 a 80 mm, mediana | 3,5 | 4 | +14% | 20 eventos; meia hora de diferença |
| Próximas 4 h, faixa 0–10, P50 | 0,79 | 0,60 | −24% | número pequeno: 0,2 mm a menos (um basculamento) |
| Transições com média e forte | — | — | 7% a 38% | probabilidades pequenas (0,0005 a 0,05); seguem as horas médias |

O que não muda: as horas fortes (3,0 contra 2,9 por ano), o mm/h das classes, as horas de evento por faixa (≤ 1,3%) e as
horas de 20, 30, 40 e 60 mm até 80 mm (iguais).

Leitura: o QC não muda o pico. Ele muda **qual estação** dá a hora, e isso pesa na chuva média e no acumulado. Sem o QC,
a regra de acumulado contaria cerca de 9% menos eventos de 40 mm em Ibura.

## 2. Com o banco: pendente

Falta rodar o passo 1 no notebook do Lucas (desligado em 14/12/2026, 17:20 UTC). Além do QC, a série do banco difere em
três pontos, que a tabela final vai separar:

- `point_rain_hourly_mp` escolhe entre as estações **aprovadas na checagem do mês** (ADR 0022); a fase 0 não tem a
  checagem do mês;
- o banco tem dado depois de 16/11/2026 e pode ter revisões da PED;
- hora molhada é > 0 na API e ≥ 0,2 mm na fase 0 (no arquivo da PED não há hora entre 0 e 0,2 mm, então o efeito esperado
  é zero).
