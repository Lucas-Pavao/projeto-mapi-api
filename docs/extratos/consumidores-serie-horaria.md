# Quem consome a série horária de chuva do ponto (decisão 2 do Lucas, 30/11/2026)

- **A série:** `point_rain_hourly`, a chuva do ponto hora a hora pela regra do ADR 0022 (`PointRainComposer`, "chuva-ponto-v4":
  o maior valor entre as estações válidas a até 5 km). Dela derivam a view `point_rain_accum_v` (3, 6, 12 e 24 h) e a
  `point_physical_inputs_v` (V27).
- **Decisão:** a série passa para `MAIS_PROXIMA`. O catálogo já usado nas Fases 13 a 15 não é reescrito; a versão nova fica ao
  lado, com a quebra datada, e o card mostra a estação e a distância.
- **Antes de mudar:** esta lista vai para o Lucas.
- **Cuidado:** o `POST /api/admin/chuva-ponto/rebuild` (`PointRainServiceImpl`) **apaga e regrava** a faixa pedida. Trocar a
  regra ali sobrescreveria a série antiga. A versão nova precisa de lugar próprio: uma tabela ao lado ou uma coluna de método
  na chave.

Agrupados pelo que acontece com cada um (aprovado pelo Lucas em 30/11; implementado na V51):

| O que acontece | Consumidores | Onde |
|---|---|---|
| **Passa a ler a série da estação mais próxima** (`point_rain_hourly_mp`), com a estação e a distância visíveis | card "chuva medida" (3, 6 e 24 h), na tela do ponto e no mapa; análise de local (Minha rua) | `GET /api/pontos/{slug}/chuva-medida` (`point_rain_accum_mp_v`); `LocationAnalysisServiceImpl`; front `useMeasuredRain` (pontos e mapa) |
| **Ganha a versão nova ao lado**, com a quebra datada; a antiga fica | eventos de chuva (ADR 0017) e o resumo por tipo | `RainEventServiceImpl` |
| **Fica no máximo até um re-treino** (paridade entre treino e serviço) | chuva medida da previsão ao vivo; exportação para a IA e a proveniência da chuva (V32); entradas físicas por ponto e hora (V27) | `PointRainInputServiceImpl`; `DataExportServiceImpl`; `point_physical_inputs_v` |
| **Não muda** | catálogo da reprodução (ADR 0034): é outra regra, o total do dia da estação mais chuvosa, e são dias já usados; controle de qualidade ao vivo e unificação de estações: usam a série por estação | `SimulacaoRepository.chuvaDiaria`; `LiveQualityControlImpl`, `StationUnificationServiceImpl` |

## Como ficou (V51, 30/11/2026)

- **Tabela nova:** `point_rain_hourly_mp`, com a mesma forma e a regra `chuva-ponto-mp-v1`, preenchida pela mesma rotina com
  `metodo=MAIS_PROXIMA`. Ela só escreve na tabela dela (`docs/sistema/INGESTAO.md`, exceção à regra de não sobrescrever).
- **View:** `point_rain_accum_mp_v`, com os acumulados.
- **Quebra:** `source_series_break` com `MUDANCA_DE_METODO`, 30/11/2026 17h12:38 UTC,
  `affects = {alerta, card_chuva_medida, minha_rua, eventos_chuva}`.
- **PED periódica:** recalcula as duas tabelas.
