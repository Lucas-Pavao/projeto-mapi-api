# Rodadas avulsas do ECMWF IFS 9 km: relatório da carga (V57, ADR 0048)

- Situação: **parcial**. A carga começou em 12/12/2026 às 16:53 UTC, com a janela de 12 h (V57).
- A V58 alarga a janela para 16 h e apaga as rodadas OK, que são pedidas de novo (seção 3). Desde 13/12/2026, cada rodada
  pede uma coordenada por célula (3 em vez de 5), com 120 rodadas por hora (ADR 0048, Ritmo). Refazer as tabelas abaixo
  quando a carga terminar.
- Para refazer: `docker exec -i mapi-db psql -U mapi_user -d mapi_db < scripts/single-runs/relatorio.sql`.
- Fonte dos dados: Single Runs API do Open-Meteo, modelo `ecmwf_ifs`, 5 pontos ativos. O bruto de cada resposta está
  em `raw_observation`, com a chave `single_run|ecmwf_ifs|<início>`.

## 1. Primeira volta (12/12/2026, 16:54 a 17:06 UTC, 10 rodadas)

| Início da rodada | Situação | Linhas |
|---|---|---|
| 12/12/2026 06Z, 00Z; 11/12 18Z, 12Z, 06Z, 00Z; 10/12 18Z | OK | 60 cada |
| 14/03/2024 00Z | OK | 60 |
| 14/03/2024 06Z | INDISPONIVEL | 0 |
| 14/03/2024 12Z | OK | 60 |

Fonte: `SELECT run_init_utc, status, rows_inserted FROM open_meteo_single_run ORDER BY checked_at`.

- Cada rodada OK tem 60 linhas (5 pontos × 12 h), de início + 9 h a início + 20 h, publicadas em início + 8 h.
  Com a V58, passam a ter 80 linhas (5 pontos × 16 h), até início + 24 h.
- Os 5 pontos ficam em 3 células da grade:

  | Célula (lat, lon) | Pontos |
  |---|---|
  | −8,119508, −34,952972 | Ibura e Imbiribeira |
  | −8,049209, −34,923065 | CIN e Derby |
  | −8,119508, −35,02997 | Jaboatão |

## 2. Conferência com a rodada gravada ao vivo

Comparei a rodada de 12/12/2026 06Z da Single Runs API com a mesma rodada que a coleta ao vivo (produto `run`) gravou:
- 55 horas em comum, com chuva e CAPE iguais nas 55 (maior diferença na chuva: 0 mm);
- a hora que falta, 15:00, a coleta ao vivo não gravou porque buscou às 15:00, quando essa hora já tinha passado;
- a coleta ao vivo marcou a publicação às 12:00:27 pelo meta.json; a carga avulsa marca 14:00 (início + 8 h).

```sql
SELECT count(*), count(*) FILTER (WHERE s.precip_mm IS NOT DISTINCT FROM r.precip_mm),
       count(*) FILTER (WHERE s.cape IS NOT DISTINCT FROM r.cape), max(abs(s.precip_mm - r.precip_mm))
FROM open_meteo_model_hour s
JOIN open_meteo_model_hour r ON r.flood_point_id = s.flood_point_id AND r.hour_end_utc = s.hour_end_utc
 AND r.model = s.model AND r.product = 'run' AND r.run_init_utc = s.run_init_utc
WHERE s.product = 'single_run' AND s.run_init_utc = '2026-12-12 06:00+00';
```

## 3. Lacunas: as rodadas de 06Z e 18Z não existem no começo do arquivo

Consultei 5 rodadas com 1 ponto em 12/12/2026, antes de a carga chegar a elas (`curl` na Single Runs API, parâmetro
`run`):

| Rodada | Resposta |
|---|---|
| 01/06/2024 06Z | não disponível |
| 01/06/2024 18Z | não disponível |
| 01/11/2024 06Z | disponível |
| 20/11/2024 06Z | disponível |
| 01/03/2025 18Z | disponível |

- Até pelo menos junho de 2024, o arquivo do IFS 9 km tem só as rodadas de 00Z e 12Z. Em 01/11/2024 a de 06Z já existe.
- A data exata em que as 4 rodadas por dia começam vai sair da tabela 1 do relatório (rodadas por mês), quando a carga
  passar por 2024.
- Nesses meses, a rodada que vale num instante t pode ter até 12 h de idade, e não 6 h. A janela gravada, de início
  + 8 h a início + 20 h (ADR 0048), **não cobre** as 4 horas à frente em todo instante.
  - Exemplo: a rodada de 00Z é publicada às 08Z e guardada até 20Z; a de 12Z só é publicada às 20Z.
  - Conferido em 14/03/2024 (rodadas de 00Z e 12Z), com Ibura e t de hora em hora: até 16Z as 4 horas existem; às 17Z
    há 3, às 18Z há 2 e às 19Z há 1.
  - Em hora cheia, faltam horas em 6 dos 24 instantes do dia (17Z a 19Z e 05Z a 07Z).
  - O mesmo acontece no período de 4 rodadas por dia sempre que uma rodada faltar.
  - Consulta: tabela `ult` com a última rodada OK publicada até t e contagem das horas em (t, t + 4 h].
  - Decisão (Lucas, 13/12/2026): alargar a janela para 16 h, de início + 8 h a início + 24 h (V58). Ela cobre as
    rodadas de 12 em 12 h e uma rodada faltando no período de 6 em 6 h, sem custo extra de chamadas.
  - As respostas da V57 pediram só 21 horas (0 a 20), então a V58 apaga as rodadas OK e elas são pedidas de novo.
- Cada rodada que falta gasta 5 chamadas da cota e fica registrada como INDISPONIVEL, com o motivo devolvido pela API.

## 4. Atraso de publicação

A medida é do meta.json do `ecmwf_ifs`, em 22 rodadas gravadas ao vivo de 22/11 a 12/12/2026:

| Mínimo | Mediana | p90 | Máximo |
|---|---|---|---|
| 5h59 | 6h09 | 6h40 | 6h55 |

Margem usada: 8 h. Fonte: seção 4 de `scripts/single-runs/relatorio.sql`.

No período, a coleta ao vivo gravou só 22 rodadas das cerca de 80 possíveis (4 por dia em 20 dias). Nos dias em que a
API esteve fora do ar, não houve coleta. Por isso a medida do atraso usa poucas rodadas, mas o maior atraso observado
fica bem abaixo da margem.

## 5. A completar quando a carga terminar

- Rodadas por mês: esperadas, OK, fora do arquivo e não pedidas (seção 1 do relatório).
- Lista das lacunas (seção 2).
- Total de linhas e de células (seção 3).
