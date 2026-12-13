# Estudo: Validação na quadra chuvosa de 2027

- **Pergunta:** O alerta (alerta único ou regra só de chuva) acerta os alagamentos de 2027, sem olhar antes?
- **Regra (escrita antes):** `PRE-REGISTRO-VALIDACAO-2027.md` e [`PRE-REGISTRO-REGRA-SO-CHUVA-2027.md`](../../PRE-REGISTRO-REGRA-SO-CHUVA-2027.md): POD ≥ 0,7 com FAR ≤ 0,5 no total dos pontos [fechar]; menos de 10 eventos = inconclusivo.
- **Resultado:** Ainda não rodou: depende da quadra chuvosa de 2027. Os números marcados [fechar] dependem do orientador.
- **Decisão:** Regra só de chuva (R60) e R-prev entram como candidatas; o balde fica em sombra como explicação (ADR 0038). O congelamento está em `CONGELAMENTO-2027.md`.

## Arquivos

- [`2026-11-30-fase15-etapa-chuva.md`](2026-11-30-fase15-etapa-chuva.md)
- [`2026-11-30-fase15-ficha-e-balde-unico-design.md`](2026-11-30-fase15-ficha-e-balde-unico-design.md)
- [`CONGELAMENTO-2027.md`](CONGELAMENTO-2027.md)
- [`PRE-REGISTRO-VALIDACAO-2027.md`](PRE-REGISTRO-VALIDACAO-2027.md)
- ia: [`reports/fase15/checagem_ibura.md`](https://github.com/Lucas-Pavao/projeto-mapi-ai/blob/main/reports/fase15/checagem_ibura.md) (checagem do portão em Ibura)
- ia: [`reports/fase15/checagem_mascarenhas.md`](https://github.com/Lucas-Pavao/projeto-mapi-ai/blob/main/reports/fase15/checagem_mascarenhas.md) (checagem em Mascarenhas)

O pré-registro da regra só de chuva fica em [`docs/PRE-REGISTRO-REGRA-SO-CHUVA-2027.md`](../../PRE-REGISTRO-REGRA-SO-CHUVA-2027.md), fora desta pasta, porque o `scripts/modelo_card.py` da ia lê esse caminho.
