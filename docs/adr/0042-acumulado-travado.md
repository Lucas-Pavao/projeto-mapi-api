# 0042 — Regra de QC: acumulado travado

- Status: proposto
- Data: 2026-12-12
- Decisores: Claude (autor), Lucas
- Tarefa: Onda 20, fase 4 (QC dos pluviômetros); regra do ADR 0041

## Contexto

Um contador travado aparece de dois jeitos no dado da PED, que manda o incremento de cada bloco:

1. **O mesmo valor positivo repetido.** Exemplos, todos de `reports/qc_pluviometros/calibracao.json` no projeto-mapi-ai:
   - Córrego Jenipapo (`261160608A`): 0,2 mm em 391 leituras seguidas, de 26/03 a 04/04/2019. A estação marcou 79,2 mm
     no período; as vizinhas a até 10 km marcaram de 103 a 155 mm.
   - A mesma estação, em 203 leituras de 06 a 10/02/2019: 41,2 mm, com as vizinhas entre 0 e 3,7 mm.
2. **Zero com as vizinhas molhadas.** É o `STUCK_ZERO` da checagem mensal. Um defeito de alguns dias some na soma do mês.

Corridas do mesmo valor positivo até 2025: 24.101 com 3 leituras ou mais, 2.976 com 6 ou mais, 685 com 12 ou mais e
66 com 36 ou mais. Em todos os tamanhos, as vizinhas marcaram menos de 20% da estação em 21% a 48% das corridas
(amostra de até 400 por tamanho). Garoa real dá corridas curtas de 0,2 mm, então a discordância das vizinhas sozinha
não separa defeito de chuva fraca. O que separa é a duração: chuva real não mantém o mesmo incremento por 6 h.

## Opções consideradas

### A — Corrida longa, sem olhar as vizinhas, mais dia em zero

Simples e com assinatura física clara. Contra: o limiar de 36 leituras é critério [sem fonte].

### B — Corrida curta (6 ou mais) com as vizinhas discordando

Pega mais defeitos curtos. Contra: mistura esta regra com a de vizinho incoerente, e em 6 leituras ainda há muita garoa.

## Decisão

Opção A. A leitura ganha `ACUMULADO_TRAVADO` (SUSPEITA) quando:

- **valor repetido:** faz parte de 36 leituras seguidas ou mais com o mesmo valor positivo, sem lacuna entre elas
  (6 h em blocos de 10 min); ou
- **dia em zero:** cai num dia (UTC) em que a estação soma menos de 1 mm nas horas em comum com cada vizinha. Valem as
  vizinhas a até 10 km com 20 mm ou mais nessas horas; são precisas pelo menos 2, e a estação precisa ter leitura em
  80% das horas do dia ou mais. São os limiares do `STUCK_ZERO` (1 mm, 20 mm, 2 vizinhas, 10 km), num dia em vez de
  num mês.

## Consequências

- **Resultado:** 4.394 leituras por valor repetido e 26.890 por dia em zero, em 834 estação-dias (fonte:
  `manifesto.json`, detalhe).
- Vila da Fábrica (4.579 leituras), São Lourenço da Mata II, da ANA (2.734), e Brega e Chique (2.494) lideram
  (fonte: `reports/qc_pluviometros/estacoes.csv`).
- Chuva muito localizada (uma célula que molha 2 vizinhas e não a estação) pode virar falso dia em zero. Por isso o
  nível é SUSPEITA, não ERRO.

## Condições que reabririam a decisão

- A fase 6 mostrar dia em zero em evento confirmado pelo radar ou por outra fonte.
