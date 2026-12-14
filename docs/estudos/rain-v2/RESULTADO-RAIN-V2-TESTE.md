# Resultado do rain_v2.1 no teste de 2026 (abertura única)

- Data: 2026-12-14
- Pré-registro: `docs/PRE-REGISTRO-RAIN-V2.md` (seção 4) e `docs/EMENDA-1-PRE-REGISTRO-RAIN-V2.md`
- Decisão de abrir: Lucas, 14/12/2026, com a rain_v2.1 (emenda 1, seção 3: a v2.1 também falhou fora do bloco)
- Registro antes de rodar: ia `reports/rain_v2/ABERTURA-TESTE.json` (commit `d5d01dc`), com o sha256 do modelo
  (`cc1773f1…aaea`), do código e dos dados
- Resultado: ia `reports/rain_v2/teste.json` (commit `10d9355`); código em `mapi_ai/rain_v2/teste.py`

## Como rodou

- Ponto Av. Recife (Ibura). Bloco de teste: 01/01 a 01/12/2026. As leituras versionadas acabam em 16/11/2026 17:50 UTC,
  então 43.587 das 48.073 emissões têm alvo (fonte: `teste.json`, `linhas_com_alvo_0_1h`).
- Casos positivos por janela: 129 em ATENÇÃO, 21 em chuva forte e 167 em 10 mm/h. Há 4 eventos de chuva forte e 20 de
  10 mm/h na janela de 0 a 1 h.
- A primeira chamada caiu ao carregar o modelo, antes de qualquer conta: a classe `Platt` foi salva como `__main__.Platt`.
  A segunda chamada expôs a classe no `__main__`, sem mudar código, modelo ou registro (a trava `conferir` passou).

## Critérios (seção 4 do pré-registro)

IC 95% por bootstrap em blocos de dia (fonte: `teste.json`).

| Critério | Resultado | Passa? |
|---|---|---|
| Ganho de pinball sobre a persistência, IC > 0, todas as janelas | 0,390 [0,358; 0,421] / 0,399 / 0,409 / 0,407; IC inferior ≥ 0,358 | sim |
| Cobertura P10–P90 nas linhas com chuva entre 75% e 85% | 0,646 / 0,628 / 0,675 / 0,688 | não |
| Cobertura ≥ 60% nas horas com ≥ 10 mm/h | 0,018 / 0 / 0 / 0 | não |
| 0–1 h: antecedência mediana ≥ 30 min em 10 mm/h | 0 min; 14 de 20 eventos avisados | não |
| 0–1 h: não mais falsos que o rain_v3 (chuva forte) | 43.566 contra 2 | não |
| 0–1 h: SEDI maior que o do rain_v3 (chuva forte) | sem valor (taxa de falso alarme ~1) contra 0,772 | não |
| 1–2 h: BSS em 10 mm/h > 0 com IC > 0 | 0,024 [0,013; 0,039] | sim |
| 2–4 h: BSS > 0 | 10 mm/h 0,016 [0,008; 0,034] e 0,013 [0,006; 0,028]; ATENÇÃO e chuva forte também > 0 | sim |
| 2–4 h: BSS melhor que o do IFS bruto | 10 mm/h: 0,016 e 0,013 contra 0,003 e 0,003; chuva forte: 0,0035 contra 0,003 | sim, sem IC da diferença |

## O que os números escondem

1. **Parte do BSS vem da climatologia, não do modelo.** A climatologia foi ajustada em 2024–2025. Em 2026, uma
   previsão de "nunca chove" já tem BSS de 0,0157 em ATENÇÃO, 0,0033 em chuva forte e 0,0089 em 10 mm/h (conta:
   1 − prevalência ÷ Brier da climatologia, com os números do `teste.json`). O rain_v2.1 fica perto disso em ATENÇÃO
   (0,016 a 0,019) e em chuva forte (0,0035). Ele só passa com folga em 10 mm/h de 0 a 1 h (0,062) e de 1 a 2 h (0,024).
2. **Os limiares de aviso ficaram muito baixos.** Eles saem do maior CSI nas previsões fora do bloco do treino. Em
   chuva forte o limiar é ~0,0001, e o modelo avisa em quase toda linha: 21 acertos e 43.566 falsos de 0 a 1 h. Os
   "4 de 4 eventos fortes avisados com 60 min" são efeito disso, não habilidade. O mesmo vale para ATENÇÃO de 1 a 2 h
   (27.121 falsos) e para os três limiares de 3 a 4 h.
3. **O sinal no teste é melhor que no treino.** No treino fora do bloco, o BSS em 10 mm/h era negativo em todas as
   janelas, com IC abaixo de zero (`reports/rain_v2/bases.json`). No teste ele é positivo. A causa não foi medida.
   Hipóteses: a estação do alvo mudou (Areias em 2024, Imbiribeira em 2025, fase 6), e a climatologia de 2024–2025
   ficou mal calibrada para 2026.
4. **O rain_v3 pode estar favorecido.** Em 2026 ele vem do modelo final, e o corte de treino não está no metadata.

## Leitura

Pelo pré-registro, o rain_v2.1 não passa nos critérios de cobertura nem nos de evento de 0 a 1 h. Ele passa no ganho de
pinball e no BSS de 1 a 4 h. O ganho de BSS só é claro em 10 mm/h nas duas primeiras horas. A regra de desempate
("a janela em que o rain_v2 não ganhar da melhor base publica a base") não diz qual métrica decide. De 0 a 1 h o modelo
ganha da persistência e da climatologia no pinball e no BSS, mas perde do rain_v3 nos avisos de chuva forte. O que vai
para o modo sombra é decisão do Lucas.
