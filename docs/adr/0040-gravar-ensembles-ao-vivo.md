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

1. Tabela `open_meteo_ensemble_hour` (V56), fonte `OPEN_METEO_ENSEMBLE` no `source_registry`. A migração nasceu V55 e
   foi renumerada em 2026-12-12: o banco no ar já tem a V55 do PR #106 (`teto_fisico_chuva_canonica`, aplicada em
   2026-12-10 14:02; fonte: `flyway_schema_history` do `mapi-db`). Por isso o #106 entra na main antes deste PR.
2. Coleta a cada 3 h (`OpenMeteoEnsembleSyncTask`); resposta igual à última não gera linha. Guarda as próximas 48 h.
3. As-of conservador: `issued_before_utc` = instante da coleta.
4. Modelos configuráveis (`OPEN_METEO_ENSEMBLE_MODELS`), padrão `ecmwf_ifs025_ensemble,ecmwf_aifs025_ensemble,ncep_gefs025`.
   Nomes conferidos em 2026-12-12 na lista de modelos da documentação da Ensemble API (fonte:
   `open-meteo-website/src/routes/en/docs/ensemble-api/options.ts`). Os nomes antigos do PR (`ecmwf_ifs025`,
   `ecmwf_aifs025`, `gfs025`) ainda são aceitos pela API e devolveram as mesmas séries, mas não estão na documentação.
   Chamada real para Ibura (−8,12; −34,94) em 2026-12-12 15:16 UTC: IFS 51 membros, AIFS 51, GEFS 31; `utc_offset_seconds`
   = 0; todas as chaves de `hourly` além de `time` casam com `precipitation(_memberNN)?`. Um nome errado só derruba
   aquele modelo (status `PARTIAL`).
6. Alarme de fonte velha (padrão da V33): `max_age_minutes = 480`. Idade = a do modelo mais atrasado, medida pela coleta
   mais recente que gravou linha nova. Um modelo retirado da configuração continua alarmando até sair da janela de 60 dias.
5. Nada disso entra em modelo, alerta ou tela até haver uma quadra chuvosa gravada.

## Consequências

- Em abril de 2027 haverá ~4 meses de ensembles gravados; na quadra de 2027, o primeiro período com ensemble e chuva forte.
- Sem bruto, uma mudança de resumo exige esperar dados novos.
- A chuva "horária" do ensemble não é horária. Nas respostas reais de 2026-12-12 (fixtures em
  `src/test/resources/open-meteo-ensemble/`), o valor se repete em blocos: 3 h no IFS e no GEFS, 6 h no AIFS (o Open-Meteo
  reparte o acumulado do passo nativo igualmente entre as horas). Para 0–4 h, só o acumulado do bloco tem sentido.
- A API devolve chuva negativa pequena (artefato de desacumular): 22 de 3672 valores no IFS, 42 de 3672 no AIFS e 6 de 2232
  no GEFS, com mínimo de −0,03 mm; a média dos membros ficou abaixo de zero em 3 das 72 horas do GEFS (fonte: mesmas
  fixtures). O resumo grava o que a API entrega, sem corte; quem usar a tabela corta em zero.

## Condições que reabririam a decisão

- Espaço em disco folgado (gravar membros brutos).
- O Open-Meteo passar a arquivar rodadas de ensemble.
