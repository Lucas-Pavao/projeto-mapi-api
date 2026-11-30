# Quem consome a série horária de chuva do ponto (decisão 2 do Lucas, 30/11/2026)

- **A série:** `point_rain_hourly`, a chuva do ponto hora a hora pela regra do ADR 0022 (`PointRainComposer`, "chuva-ponto-v4":
  o maior valor entre as estações válidas a até 5 km). Dela derivam a view `point_rain_accum_v` (3, 6, 12 e 24 h) e a
  `point_physical_inputs_v` (V27).
- **Decisão:** a série passa para `MAIS_PROXIMA`. O catálogo já usado nas Fases 13 a 15 não é reescrito; a versão nova fica ao
  lado, com a quebra datada, e o card mostra a estação e a distância.
- **Antes de mudar:** esta lista vai para o Lucas.
- **Cuidado:** o `POST /api/admin/point-rain/rebuild` (`PointRainServiceImpl`) **apaga e regrava** a faixa pedida. Trocar a
  regra ali sobrescreveria a série antiga. A versão nova precisa de lugar próprio: uma tabela ao lado ou uma coluna de método
  na chave.

| # | Consumidor | Onde | Para que serve | Proposta |
|---|---|---|---|---|
| 1 | Card "chuva medida" (3, 6 e 24 h) | `GET /api/pontos/{slug}/chuva-medida` (`PointRainController`, `point_rain_accum_v`); front `features/points/hooks/useMeasuredRain.ts` e `features/map/hooks/useMeasuredRain.ts` | o que o usuário vê como chuva que já caiu no ponto | **trocar**, e mostrar a estação e a distância (o DTO já tem `stationId`/`distanceM` por hora) |
| 2 | Análise de local (Minha rua) | `LocationAnalysisServiceImpl`, que usa o `PointRainComposer` no centro da célula | chuva medida de um endereço qualquer | **trocar junto com o card**: é a mesma pergunta do usuário |
| 3 | Eventos de chuva (ADR 0017) e o resumo por tipo | `RainEventServiceImpl` (fonte `CEMADEN_PED`) | catálogo de eventos fortes por ponto | **versão nova ao lado** (fonte ou parâmetro `metodo`), com a quebra datada; a antiga fica |
| 4 | Catálogo da reprodução (ADR 0034) | `SimulacaoRepository.chuvaDiaria`: total do dia da estação **mais chuvosa**, direto dos blocos | dias com relato e controles de 15 a 40 mm | **não muda** (é outra regra e são dias de calibração já olhados); anotar a regra no ADR 0034 |
| 5 | Chuva medida da previsão ao vivo | `PointRainInputServiceImpl` ("com a regra do treino, chuva-ponto-v4"), chamado pelo `MapiServiceImpl` | entradas medidas dos modelos ao vivo | **manter o máximo** até um re-treino: trocar quebra a paridade entre treino e serviço |
| 6 | Exportação para a IA (`/api/export/ia-dataset`) e a proveniência da chuva (V32, rótulo estratificado) | `DataExportServiceImpl` | contrato de treino (logreg_v3, que saiu em 20/11, e qualquer modelo novo) | **manter** a coluna atual e acrescentar a série nova como colunas ao lado, com nome próprio |
| 7 | Entradas físicas por ponto e hora (V27) | `point_physical_inputs_v` sobre `point_rain_hourly` | entradas do modelo v3 (etapa A3) | **manter** até re-treino; a nova entra ao lado se algum modelo pedir |
| 8 | Controle de qualidade ao vivo e unificação de estações | `LiveQualityControlImpl`, `StationUnificationServiceImpl` | usam a série **por estação** (`canonical_rain_hourly_v`), não a do ponto | **não muda** |

## Proposta de implementação (para aprovar)

- **Tabela nova:** `point_rain_hourly_mp` (migração aditiva), com o mesmo formato e a estação e a distância de cada hora,
  preenchida pela mesma rotina com o método `MAIS_PROXIMA`. Os itens 1, 2 e 3 passam a ler dela. Os itens 5, 6 e 7 continuam
  na tabela atual.
- **Quebra de série:** uma linha em `source_series_break` com a data e `affects = {card, eventos, minha_rua}`.
- **Front:** o card mostra "estação X a Y km". O texto de origem diz "estação mais próxima" em vez de "maior valor".
