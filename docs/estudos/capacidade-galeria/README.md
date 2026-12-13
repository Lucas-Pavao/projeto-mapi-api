# Estudo: Capacidade da galeria por ponto

- **Pergunta:** Quanta água a galeria de cada ponto engole, com fonte (cadastro ESIG da EMLURB)?
- **Regra (escrita antes):** Capacidade pelo cadastro (pré-registro de 21/11), faixa por ponto (Fase 4.1) e calibração inversa só se ≥ 3 positivos, IC95 de κ com largura ≤ 0,5 e ganho ≥ 0,05 (Fase 4.3).
- **Resultado:** Faixa por ponto adotada (ADR 0032). Calibração: nenhum κ adotado; Mascarenhas teve IC de largura 0,65 e ganho de 0,025 (fonte: ia `reports/calibracao/RELATORIO.md`).
- **Decisão:** O alerta usa a regra da faixa: ALERTA com Q_max, ATENÇÃO com Q_min (ADR 0032).

## Arquivos

- [`PRE-REGISTRO-CALIBRACAO-INVERSA.md`](PRE-REGISTRO-CALIBRACAO-INVERSA.md)
- [`PRE-REGISTRO-CAPACIDADE-EFETIVA.md`](PRE-REGISTRO-CAPACIDADE-EFETIVA.md)
- [`PRE-REGISTRO-CAPACIDADE-GALERIA.md`](PRE-REGISTRO-CAPACIDADE-GALERIA.md)
- [`PROPOSTA-REGRA-AREA-CONTRIBUICAO.md`](PROPOSTA-REGRA-AREA-CONTRIBUICAO.md)
- ia: [`reports/calibracao/RELATORIO.md`](https://github.com/Lucas-Pavao/projeto-mapi-ai/blob/main/reports/calibracao/RELATORIO.md) (calibração inversa)
- ia: [`reports/reconstrucao/RELATORIO.md`](https://github.com/Lucas-Pavao/projeto-mapi-ai/blob/main/reports/reconstrucao/RELATORIO.md) (quantos alertas a faixa daria em 5 anos)
