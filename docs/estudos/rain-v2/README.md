# Estudo: rain_v2, previsão de chuva de 0 a 4 h em Ibura (onda 20)

- **Pergunta:** Um LightGBM com pluviômetros vizinhos e o IFS 9 km prevê a chuva de Ibura de 0 a 4 h melhor que as bases?
- **Regra (escrita antes):** `docs/PRE-REGISTRO-RAIN-V2.md` (f94f81f) e `docs/EMENDA-1-PRE-REGISTRO-RAIN-V2.md` (1c23746). Os dois ficam na raiz de `docs/`.
- **Resultado:** a rain_v2.1 não passa na cobertura nem nos eventos de 0 a 1 h. Passa no pinball (ganho de 0,39 a 0,41) e no BSS de 1 a 4 h (fonte: `RESULTADO-RAIN-V2-TESTE.md`).
- **Decisão:** o que vai para o modo sombra está pendente com o Lucas.

## Arquivos

- [`RESULTADO-RAIN-V2-TESTE.md`](RESULTADO-RAIN-V2-TESTE.md): abertura única do teste de 2026
- ia: `reports/rain_v2/` (`RELATORIO-FASE6.md`, `RELATORIO-TREINO.md`, `bases.json`, `ABERTURA-TESTE.json`, `teste.json`)
- ADR 0049 (rótulos e bases)
