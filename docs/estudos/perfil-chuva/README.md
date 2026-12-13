# Estudo: Perfil da chuva prevista (pico de 10 min)

- **Pergunta:** Como espalhar a chuva prevista de 1, 3 e 6 h em passos de 10 min sem apagar o pico?
- **Regra (escrita antes):** `PRE-REGISTRO-PERFIL-CHUVA.md`: escolher pelo menor MAE do pico no teste do rain_v1, com IC que não cruze zero.
- **Resultado:** Venceu (a) "prever o pico": MAE médio 1,69 mm contra 1,87 mm do bloco alternado (fonte: ia `reports/perfil_chuva/RELATORIO.md`).
- **Decisão:** O balde a 10 min usa o pico previsto (ADR 0032).

## Arquivos

- [`PRE-REGISTRO-PERFIL-CHUVA.md`](PRE-REGISTRO-PERFIL-CHUVA.md)
- ia: [`reports/perfil_chuva/RELATORIO.md`](https://github.com/Lucas-Pavao/projeto-mapi-ai/blob/main/reports/perfil_chuva/RELATORIO.md) (resultado)
