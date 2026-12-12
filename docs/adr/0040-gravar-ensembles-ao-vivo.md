# 0040 — Gravar os ensembles do Open-Meteo ao vivo, desde já

- Status: proposto (implementado na branch `onda20/ensembles`; liga no próximo implante, se aprovado)
- Data: 2026-12-12
- Decisores: Claude (autor), Lucas
- Tarefa: plano do rain_v2, semana de 14 a 18/12 (item "gravar ensembles")

## Contexto

O plano do rain_v2 usa ensembles (vários membros da mesma previsão) para dar a chance de chuva forte nas janelas de 2 a
4 h. A Ensemble API do Open-Meteo não guarda rodadas passadas: só existe a rodada do momento. Sem gravar agora, não haverá
histórico de ensemble para treinar nem para avaliar em 2027.

## Opções consideradas

### A — Gravar cada membro, com o bruto

- A favor: guarda tudo.
- Contra: 51 membros x 72 h x 5 pontos x 3 modelos x 4 coletas por dia dão ~2 GB por ano só de bruto (estimativa), com o
  disco já apertado (`docs/extratos/radar-apac.md`, §2).

### B — Gravar o resumo dos membros por hora (escolhida)

- A favor: média, P10, P50, P90, máximo e fração de membros com ≥ 1, 5 e 10 mm na hora. É o que o rain_v2 vai usar.
  Poucas linhas por coleta.
- Contra: não dá para recalcular outro resumo depois. O SHA-256 da resposta fica gravado para provar de onde veio.

## Decisão

1. Tabela `open_meteo_ensemble_hour` (V55), fonte `OPEN_METEO_ENSEMBLE` no `source_registry`.
2. Coleta a cada 3 h (`OpenMeteoEnsembleSyncTask`); resposta igual à última não gera linha. Guarda as próximas 48 h.
3. As-of conservador: `issued_before_utc` = instante da coleta.
4. Modelos configuráveis (`OPEN_METEO_ENSEMBLE_MODELS`), padrão `ecmwf_ifs025,ecmwf_aifs025,gfs025`. Conferir os nomes
   na documentação da Ensemble API antes de ligar: um nome errado só derruba aquele modelo (status `PARTIAL`).
5. Nada disso entra em modelo, alerta ou tela até haver uma quadra chuvosa gravada.

## Consequências

- Em abril de 2027 haverá ~4 meses de ensembles gravados; na quadra de 2027, o primeiro período com ensemble e chuva forte.
- Sem bruto, uma mudança de resumo exige esperar dados novos.
- Falta alarme de fonte velha para `OPEN_METEO_ENSEMBLE` (seguir o padrão da V33 numa etapa seguinte).

## Condições que reabririam a decisão

- Espaço em disco folgado (gravar membros brutos).
- O Open-Meteo passar a arquivar rodadas de ensemble.
