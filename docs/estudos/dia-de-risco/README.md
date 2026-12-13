# Estudo: "Dia de risco" e previsão do INMET (onda 15)

- **Pergunta:** A previsão numérica (ICON, IFS) diz o dia de chuva forte melhor que a climatologia?
- **Regra (escrita antes):** Regra escrita antes em `mapi_ai/dayrisk/config.py` da ia (commit `3d9e5af`): BSS com IC acima de zero na validação.
- **Resultado:** Não passou: o melhor (ICON, H = 12 h) teve BSS 0,071 com IC de −0,081 a 0,260 (fonte: ia `reports/day_risk/RELATORIO.md`).
- **Decisão:** O horizonte do dia fica só com o INMET (ADR 0029). O que a rota do INMET entrega está em `RELATORIO-HORIZONTES.md`.

## Arquivos

- [`RELATORIO-HORIZONTES.md`](RELATORIO-HORIZONTES.md)
- ia: [`reports/day_risk/RELATORIO.md`](https://github.com/Lucas-Pavao/projeto-mapi-ai/blob/main/reports/day_risk/RELATORIO.md) (resultado)
