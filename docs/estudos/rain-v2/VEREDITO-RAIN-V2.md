# Veredito do rain_v2 (onda 20) visto da onda 21

- Data: 2026-12-14. Onda 21, fase 5.
- Fonte dos números: ia `reports/rain_v2/teste.json` (teste de 2026, aberto uma vez em 14/12/2026 com a rain_v2.1) e
  ia `reports/rain_v2/RELATORIO-TREINO.md`. O resultado completo, critério por critério, está em
  `RESULTADO-RAIN-V2-TESTE.md` (PR api #121). O teste de 2026 **não** foi reaberto para este texto.
- Ponto: Av. Recife (Ibura). 43.587 emissões com alvo de 0 a 1 h, de 01/01 a 16/11/2026.

## Em uma frase

O rain_v2 acertou a **quantidade** de chuva típica e falhou em **avisar o pico**. O pico não é o que alaga Ibura: Ibura
alaga pela chuva somada no evento.

## 1. A quantidade funcionou

| Janela | Pinball do rain_v2.1 | Persistência | Climatologia | Ganho sobre a persistência (IC 95%) |
|---|---:|---:|---:|---|
| 0–1 h | 0,086 | 0,140 | 0,111 | 0,390 (0,358 a 0,421) |
| 1–2 h | 0,094 | 0,157 | 0,111 | 0,399 (0,360 a 0,433) |
| 2–3 h | 0,097 | 0,164 | 0,111 | 0,409 (0,373 a 0,443) |
| 3–4 h | 0,102 | 0,173 | 0,111 | 0,407 (0,371 a 0,441) |

(fonte: `teste.json`, `resultado.teste.<modelo>.janela_<n>.pinball` e `ganho_pinball_sobre_persistencia`; IC por
bootstrap em blocos de dia.) No treino, fora do bloco, o ganho era de 0,34 a 0,37 (`RELATORIO-TREINO.md`). O resultado
se repetiu.

## 2. O aviso de pico falhou

| O que se mediu (0–1 h) | Número | Fonte (`teste.json`, `rain_v2_1`) |
|---|---|---|
| ATENÇÃO de 10 min: casos avisados | **0 de 129** (49 falsos) | `janela_0.limiares.atencao_10min.tabela` |
| Chuva forte em 60 min: limiar de aviso (maior CSI no treino) | **0,000108** | `janela_0.limiares.forte_60min.limiar_de_aviso` |
| Chuva forte em 60 min: tabela | 21 acertos, **43.566 falsos**, 0 negativos | `janela_0.limiares.forte_60min.tabela` |
| Cobertura P10–P90 nas horas de ≥ 10 mm/h | 0,018 (0–1 h); 0 nas outras | `janela_<n>.cobertura_p10_p90_10mmh` |
| 10 mm/h: antecedência mediana | 0 min (14 de 20 avisados) | `antecedencia_10mmh_0_1h` |

- Com limiar de ~0,0001, o alarme de chuva forte fica **sempre ligado**: liga em todas as 43.587 emissões.
- Por isso a frase "4 de 4 eventos fortes avisados com 60 min" (`antecedencia_forte_0_1h`) **não deve ser relatada**. Ela
  só mede o alarme ligado o tempo todo, não habilidade.

## 3. Por que: o alvo era o pico

- O rain_v2 prevê a chuva do ponto nos próximos 10 a 60 min. O aviso dele dispara pela **intensidade**.
- Na série de 5 anos de Ibura (onda 21, fase 0; ia `analysis/chuva-acumulada/saida/regras_gap3.csv`):
  - a R60 móvel (≥ 25,15 mm em 60 min) liga em 4,4 dias por ano e pega **2** dos 5 dias de alagamento verificados;
  - "acumulado do evento ≥ 40 mm" liga em 16,8 dias por ano e pega os **5**;
  - a linha de base "chuva em 6 h ≥ 25 mm" da validação também pega os 5, com 15,6 dias por ano.
- Esses 5 dias são conferência **circular** (foram eles que motivaram a pergunta). Não provam a regra de acumulado; só
  mostram que um alvo de pico não descreve o que alaga Ibura.
- A pergunta segue na onda 21: R-ACUM como candidata da validação de 2027 (emenda 2 e ADR 0051, rascunhos no PR api #124).

## 4. O que isto não decide

- O que vai para o modo sombra continua com o Lucas (`RESULTADO-RAIN-V2-TESTE.md`, "Leitura").
- Treinar um rain_v2.2 está fora da onda 21.
