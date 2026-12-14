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

## 2. Com o banco (14/12/2026, notebook do Lucas)

**Como rodou:** o serviço da rota (`RainTableServiceImpl`) com os repositórios de verdade sobre o `mapi_db`, numa conexão só
de leitura (`default_transaction_read_only`), sem subir o Spring:

```bash
MAPI_DB_PASS=... ./mvnw test -Dtest=RainTableConciliacaoTest -Dconciliacao.dir=<pasta> -Dconciliacao.banco=true \
  -Dconciliacao.cuts=0.2,5.0,25.15 -Dconciliacao.sufixo=_corte5
python scripts/onda21/conciliar.py <pasta>/tabela_ibura_gap3_corte5.json \
  ../projeto-mapi-ai/analysis/chuva-acumulada/saida docs/estudos/chuva-acumulada/conciliacao-banco-corte5.csv
```

- **Período:** Ibura, 01/09/2021 a 16/11/2026 17:00 UTC.
- **Parâmetros:** `dryGapHours=3`, `minEventMm=0.2`.
- **Fase 0:** a do branch `onda21/chuva-acumulada` da ia (e9224f0).
- **Tabelas:**
  - `conciliacao-banco-corte5.csv` usa os cortes da fase 0 (0,2/5/25,15);
  - `conciliacao-banco.csv` usa os da API (0,2/5,03/25,15).

### 2.1 Resultado

- **Cortes da fase 0:** 78 números, 7 acima de 5%.
- **Cortes da API:** 10 acima de 5%. As 3 a mais são transições que mudam com o corte de 5,03, porque as horas de 5,0 mm
  passam a "fraca".

| Número | Fase 0 (com QC) | Rota (banco) | Diferença |
|---|---:|---:|---:|
| Horas válidas | 43.738 (95,78%) | 43.807 (95,93%) | +0,2% |
| Areias / Imbiribeira, % das horas | 72,1 / 17,0 | 72,6 / 17,1 | < 1% |
| Horas/ano: fraca, média, forte | 1.043,0; 104,0; 3,01 | 1.052,2; 105,1; 3,00 | ≤ 1% |
| Eventos de 40 mm por ano | 11,62 | 11,41 | −1,9% |
| R60 em janela móvel, dias/ano | 4,41 | 4,40 (22 dias) | −0,2% |

### 2.2 As 7 diferenças acima de 5% (cortes da fase 0)

| Número | Fase 0 | Rota | Causa |
|---|---:|---:|---|
| `X40_frac_chega_80` | 0,345 | 0,368 | Um evento a mais chega a 80 mm. A rota tem o evento de 07/07/2023 02h UTC com 83,9 mm. Na fase 0 ele começa às 08h, com 68,4 mm: as horas de 02h a 07h ficam inválidas pelo QC ou pela regra de validade. |
| `X50_h_ate_80_mediana` | 3,5 | 4 | 20 eventos: a mediana é a média dos dois do meio (3 e 4). Meia hora. |
| % das horas de 261160611G, 261160617A e 261160619A | 1,8; 0,2; 0,2 | 1,63; 0,16; 0,11 | Estações com menos de 2% das horas. Sem o QC muda qual estação dá a hora (a mesma causa do ensaio, seção 1). |
| `proximas4h` 30–60, P50 | 4,58 | 4,34 | 418 horas; 0,2 mm, ou um basculamento. |
| transição fraca → forte | 0,0008 | 0,0006 | 3 contra 4 transições em cerca de 5.200 horas. |

- **Evento de 24/04/2026:** 94,8 mm na fase 0 e 89,0 mm na rota. A hora vem de outra estação: sem o QC, a rota não troca a
  estação nas horas em que o QC a tira.
- **Mesma causa da seção 1:** o QC da onda 20 existe só na ia (ADR 0041, opção B). Nenhuma diferença acima de 5% vem do
  código da rota.

### 2.3 Diferenças de código achadas e corrigidas nesta rota

A rota foi comparada número a número com uma segunda implementação, feita em paralelo no notebook do Lucas e descartada
para ficar uma só. Foram 3 diferenças de código, corrigidas aqui:

1. **Próximas 4 h na versão estrita.**
   - A soma só vale com as 4 horas seguintes válidas, e a hora que não tem as 4 sai e é contada em
     `hoursWithoutValidNext4h`.
   - Antes a rota somava as horas válidas e deixava sair a hora com alguma das 4 faltando. Isso reproduz o número do
     pedido, mas mistura somas de 1 a 4 horas.
   - Faixa 0–10: 4.973 horas e P90 7,876 antes; 4.897 horas e P90 8,0 depois.
2. **Margem de 1 h depois do mês na carga dos blocos de 10 min.**
   - O bloco longo (30 a 60 min) que termina depois da virada do mês não entrava nos passos do fim do mês.
   - Exemplo: o evento de 01/07/2022 tinha `max60minMovelMm` de 0,731, e o certo é 0,80.
3. **R60 em janela móvel na seção `dias`** (coluna `daysWithR60Moving`).
   - Regra: 6 passos de 10 min seguidos, todos com valor, somando ≥ 25,15 mm; conta o dia local do fim da janela.
   - Dá 22 dias: 1, 7, 6, 3, 1 e 4 de 2021 a 2026, ou 4,40/ano. O pedido pega 2 de 5 dias de alagamento (fase 0).

**O que bate exatamente entre as duas implementações** (intervalo seco de 3, 6 e 12 h):

- cobertura e classes, horas e episódios;
- transições, com o mesmo corte;
- eventos: 1.675, 1.194 e 808, com início e fim iguais;
- dias com hora forte e com 24 h ≥ 80 mm;
- acumulado;
- as 5 colunas novas dos eventos.

**As sobras são de definição, e a rota fica como está:**

- **Evento que começa antes do início da janela:** a rota usa a margem de 72 h + G antes e pega o início verdadeiro (com
  12 h, 1 evento em 01/09/2021).
- **Hora inválida dentro do evento:** fica fora das próximas 4 h. A diferença é de até 0,24% nas horas.
- **Hora molhada:** é > 0 na rota e ≥ 0,2 mm na fase 0. **Medido:** o efeito é zero, com os mesmos eventos nos três
  intervalos.

**Arnês por CSV (`ibura_*.csv.gz`, sem `-Dconciliacao.banco`):**

- Ele não reproduz o banco no máximo de 10 min: fraca 0,492 e média 3,689, contra 0,497 e 3,873 com o banco.
- A conciliação vale com `-Dconciliacao.banco=true`. O modo CSV fica só para quando o banco não está acessível.
