# Estudo: Intervalo conforme (CQR) do rain_v1

- **Pergunta:** O q95 do rain_v1 cobre 95% das vezes, inclusive quando chove forte?
- **Regra (escrita antes):** `PRE-REGISTRO-CQR-RAIN-V1.md` (commit `4db67a0`, antes de rodar).
- **Resultado:** Na média cobre 96% a 97%; quando a chuva forte veio depois, só 19% a 41% (fonte: ia `reports/cqr/RELATORIO.md`).
- **Decisão:** O ajuste conforme não muda nada (Q ≈ 0) e não foi ligado; a falha em chuva forte fica declarada na validação de 2027.

## Arquivos

- [`PRE-REGISTRO-CQR-RAIN-V1.md`](PRE-REGISTRO-CQR-RAIN-V1.md)
- ia: [`reports/cqr/RELATORIO.md`](https://github.com/Lucas-Pavao/projeto-mapi-ai/blob/main/reports/cqr/RELATORIO.md) (resultado)
