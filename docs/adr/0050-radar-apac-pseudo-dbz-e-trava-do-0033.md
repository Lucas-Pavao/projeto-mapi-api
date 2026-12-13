# 0050 — Radar da APAC: rever a trava do ADR 0033 e ler as classes como pseudo-dBZ

- Status: proposto
- Data: 2026-12-13
- Decisores: Claude (autor), Lucas
- Tarefa: Onda 20, trilha do radar, fase R1.1

## Contexto

O ADR 0033 parou o radar da APAC "até a tabela de cores em dBZ", porque sem ela não haveria Marshall–Palmer. Depois disso:

- a legenda do painel é em **mm/h**, com 15 classes de 0 a 365 mm/h (`docs/extratos/radar-apac.md`, seção 4);
- o plano do rain_v2 (12/12/2026) diz que uma tese da UFPE (Farias, 2025) afirma que a APAC usa Marshall–Palmer.
  [fonte citada pelo Lucas no plano; não conferida por mim: falta a referência completa];
- a onda 16 já fez parte da R1: legenda inferida v2 (`mapi_ai/radar/legenda.py`), orientação oeste a leste, máscara fixa,
  conferência e diagnóstico (`projeto-mapi-ai/reports/radar/CONFERENCIA.md` e `DIAGNOSTICO.md`). O resultado foi
  **negativo pela regra (e)**: acerto de 0,06 na segunda metade, com 72 blocos de 10 min em dois dias. Ficaram sem
  descartar a posição fina (1 a 3 km), célula pequena contra pluviômetro pontual e a amostra pequena.

Com Marshall–Palmer, Z = 200 R^1,6 (Z em mm⁶/m³, R em mm/h; Marshall e Palmer, 1948, J. Meteor. 5:165-166, na forma
de Marshall, Hitschfeld e Gunn, 1955). Daí dBZ = 10 log10(200) + 16 log10(R) = 23,0 + 16 log10(R). Uma classe em mm/h
vira então uma classe em dBZ, que é o que o pysteps espera.

## Opções consideradas

### A — Manter a trava até a APAC mandar a tabela
A favor: nenhum número inferido. Contra: o pedido 10 à APAC não foi enviado (decisão do Lucas de 30/11). A trava fica sem
prazo, e a trilha do radar não anda.

### B — Tirar a trava só para testes offline, com pseudo-dBZ declarado como hipótese
A favor: a conversão vem de uma relação publicada, e não de ajuste nos dados. Cada saída leva a etiqueta "hipótese".
Contra: se a APAC usar outra relação Z–R, os dBZ mudam. A ordem das classes não muda, então POD e FAR por classe também
não mudam.

### C — Calibrar a relação Z–R contra os pluviômetros
Contra: é ajuste nos mesmos dados do teste de utilidade, e a onda 16 mostrou que a posição fina ainda é incerta.

## Decisão

Opção B.
- O radar da APAC sai da trava **só para os testes offline** da trilha do radar (R1.5 e, se passar, R2).
- Nada vai para tela, alerta ou modelo.
- O termo de uso continua pendente: nada derivado é publicado.
- A classe em mm/h é a medida primária.
- O pseudo-dBZ = 23,0 + 16 log10(R), com R no limite inferior da classe, é uma hipótese a confirmar com a APAC. Fica com
  a versão `pseudo-dbz-mp-v1`.
- A classe 0–0,5 mm/h não tem dBZ, porque log10(0) não existe. Ela vira "abaixo de 18,2 dBZ", que é o limite de 0,5 mm/h.
- Os passos R1.2 (orientação), R1.3 (decodificação por cor exata, com o cinza 200,200,200 numa classe à parte) e R1.4
  (máscara) **já existem desde a onda 16 e não são refeitos**.
  - A máscara ganha uma segunda regra, a dos dias secos do plano, descrita no pré-registro da R1.5.
  - Ela é relatada junto da máscara da onda 16, que ficou vazia.

## Consequências

- O teste de utilidade da R1.5 tem pré-registro próprio (`docs/estudos/radar-r1/PRE-REGISTRO-RADAR-R1-UTILIDADE.md`), e o critério de
  passar é escolha do Lucas antes de rodar.
- Se o teste não passar, o radar não entra nem na extrapolação (plano, R1.6).
- Se a APAC confirmar outra relação Z–R, a versão do pseudo-dBZ muda e a R2 roda de novo. A R1.5 não muda, porque
  usa a classe.

## Condições que reabririam a decisão

- A APAC mandar a tabela de cores ou a relação Z–R.
- A referência de Farias (2025) não dizer Marshall–Palmer.
- O termo de uso proibir até o uso offline.
