# 0044 — Regra de QC: leitura duplicada

- Status: proposto
- Data: 2026-12-12
- Decisores: Claude (autor), Lucas
- Tarefa: Onda 20, fase 4 (QC dos pluviômetros); regra do ADR 0041

## Contexto

Há três jeitos de a mesma chuva entrar duas vezes:

1. **A mesma estação em duas fontes.** O pluviômetro do Cemaden chega pela coleta ao vivo e pela PED. O braço B do
   teste de fuso mostrou que são a mesma leitura: 21 de 21 estações com o pico em L = 0 e r de 0,83 a 0,99
   (`docs/estudos/fuso-chuva/RESULTADO-FUSO-CHUVA.md`). A view `canonical_rain_block_v` já descarta a leitura ao vivo quando a PED
   informa a hora (V55).
2. **Bloco repetido na mesma série.** Não acontece: a chave de `observation` impede, e há 0 blocos sobrepostos até
   2025 (fonte: `calibracao.json`, `blocos_sobrepostos`).
3. **Duas estações no mesmo lugar.** Só um par da mesma fonte fica a menos de 200 m: Centro (`260790107A`) e Engenho
   Velho (`260790119H`), a 154 m. Nas horas com chuva em comum, os valores batem em 129 de 2.155 (fonte:
   `calibracao.json`, `pares_a_menos_de_200m`). São dois pluviômetros, não uma duplicata.

## Opções consideradas

### A — Marcar só o caso 1, como INFO, na leitura da coleta ao vivo

Igual ao que a view canônica já faz, agora visível na leitura.

### B — Marcar também pares próximos com série parecida

Sem caso no dado: o único par próximo não é duplicata.

## Decisão

Opção A. A leitura da coleta ao vivo ganha `DUPLICADA` (INFO) quando a PED da mesma estação canônica tem leitura na
mesma hora. A leitura da PED não ganha flag: ela é a que fica.

## Consequências

- **Resultado:** 9.822 leituras (fonte: `manifesto.json`).
- No relatório, as séries ao vivo aparecem com 0% de OK quando a PED já cobre o período. É o esperado: o nível delas é
  INFO, não problema.

## Condições que reabririam a decisão

- Entrar uma fonte nova que repita estação (APAC, INMET) ou um par novo a menos de 200 m.
