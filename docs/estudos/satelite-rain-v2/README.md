# Estudo: Satélite sobre o mar no rain (onda 16, Fase 6)

- **Pergunta:** O satélite GOES (RRQPE) sobre o mar ajuda a prever a chuva e a avisar antes de chover?
- **Regra (escrita antes):** `PRE-REGISTRO-RAIN-V2-SATELITE.md`: critério A (erro de quantil na validação) e B (≥ 3 eventos avisados antes da chuva no teste).
- **Resultado:** A passa só em 1 h, com 1,3% de ganho; B não passa: 0 de 28 eventos avisados antes em 1 h e 3 h (fonte: ia `reports/v4/rain_v2/RELATORIO.md`).
- **Decisão:** Satélite fica só para comparação (ADR 0033). Este "rain_v2" não é o rain_v2 da onda 20.

## Arquivos

- [`ONDA16-FASE6-SATELITE-RADAR.md`](ONDA16-FASE6-SATELITE-RADAR.md)
- [`PRE-REGISTRO-RAIN-V2-SATELITE.md`](PRE-REGISTRO-RAIN-V2-SATELITE.md)
- ia: [`reports/v4/rain_v2/RELATORIO.md`](https://github.com/Lucas-Pavao/projeto-mapi-ai/blob/main/reports/v4/rain_v2/RELATORIO.md) (resultado)
