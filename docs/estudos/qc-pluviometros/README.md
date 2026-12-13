# Estudo: QC dos pluviômetros (onda 20, Fase 4)

- **Pergunta:** Quais leituras de chuva perto de Ibura são confiáveis para treinar o rain_v2?
- **Regra (escrita antes):** Regras dos ADRs 0041 a 0047, com limiares escolhidos só com dados até 2025.
- **Resultado:** 4.695.813 leituras: OK 89,4%, FORA_DO_ALVO 9,5%, 6 com ERRO (fonte: `manifesto.json` na ia; relatório em `RELATORIO-QC-PLUVIOMETROS.md`).
- **Decisão:** Nada é apagado nem vai ao ar; as flags alimentam o alvo do rain_v2.

## Arquivos

- [`RELATORIO-QC-PLUVIOMETROS.md`](RELATORIO-QC-PLUVIOMETROS.md)
