# 0038 — Regra só de chuva como candidata a alerta principal; balde como explicação

- Status: aprovado pelo Lucas em 30/11 ("opção 1"); os números marcados com [fechar] no pré-registro dependem do orientador
- Data: 2026-11-30
- Decisores: Claude (autor), Lucas; orientador (pendente)
- Tarefa: O16-F15

## Contexto

- **O objetivo da Fase 15** era um modelo só para todos os pontos, com ficha automática e um único parâmetro calibrado por
  ponto (C_ef). O portão de plausibilidade era: dias de ALERTA por ano ≤ dias de chuva forte por ano. Ele foi checado antes
  da ficha, sem rótulo, com a chuva medida como projeção (`projeto-mapi-ai/reports/fase15/`).
- **Chuva do ponto pela estação mais próxima** (ADR 0037): os 5 pontos ficam entre 2.007 e 2.452 mm por ano, perto da normal
  INMET de 2.155,5 mm. Os dias de chuva forte caem para 3,2 a 4,6 por ano.
- **Ibura:** não passa com A + B (piso de cerca de 39 dias por ano, vindo da maré) nem com A + D (cerca de 16, vindo do canal),
  contra 4,45 dias de chuva forte. O efeito da maré fica dentro do erro do datum (±0,37 m).
- **Mascarenhas** (piloto depois da troca): não passa nem com o cano do cadastro no máximo. A + B dá 9,7 dias por ano contra
  3,24, e capacidade acima do cano não muda o resultado.
- **Por que o balde falha:** a depressão guarda pouco (113 m³ até 15 cm acima da rua) e responde a rajadas de 10 min (19 dias
  por ano), enquanto o portão olha a chuva forte de 60 min.
- **A Fase 14** (ADR 0036) já tinha dado o mesmo quadro. Nos dias de calibração, a regra "chuva forte no ponto no dia" teve o
  maior Peirce somado (0,292, contra 0,169 do alerta de hoje e 0,000 do balde genérico).

## Opções consideradas

### A — Regra só de chuva como candidata, com pré-registro próprio (escolhida)

- A favor: funciona em qualquer ponto com estação a até 5 km, sem cadastro, e teve o melhor desempenho nos dias de
  calibração.
- Contra: não diz por que alaga nem diferencia dois pontos sob a mesma chuva. A medida não tem antecedência; a prevista (R-prev)
  tem.

### B — Mudar a régua do portão (frequência de dias com relato)

- Contra: em Mascarenhas a régua seria de cerca de 4,2 dias por ano (13 dias com relato a até 2 km em 3,1 anos, de 13/05/2021
  a 25/06/2024, no catálogo do ADR 0034), e o melhor caso do balde já dá 9,7. Precisa do orientador e não resolve.

### C — Refazer a geometria do armazenamento (água espalhando pela via)

- Contra: exige refazer o terreno de todos os pontos, com regra nova e sem dado para conferir.

### D — Tirar o teto do cano (cadastro incompleto)

- Contra: não há fonte de outra saída.

## Decisão

Opção A.

- A R60 (chuva medida ≥ 25,15 mm em 60 min no ponto, estação mais próxima) e a R-prev (o `rain_alert` já gravado) entram na
  validação de 2027 como candidatas.
- A regra de decisão está em `docs/PRE-REGISTRO-REGRA-SO-CHUVA-2027.md`:
  - a R60 vira o alerta principal se cumprir o critério de sucesso e não ficar abaixo do alerta único em CSI;
  - empate fica com a R60.
- O balde (alerta único, ADR 0030 e 0035) continua em modo sombra e passa a ter o papel de explicação na tela.

## Consequências

- **Nada muda no ar.** A R60 é calculada depois do período, com o código congelado, a partir das leituras guardadas.
- **A Fase 15 para antes da ficha e do modo genérico.** O glossário, o método da chuva e a checagem ficam.
- **A dissertação ganha um resultado negativo medido:** com dado aberto, o balde físico não fica plausível em Ibura nem em
  Mascarenhas. O motivo também fica registrado.
- **Pior:** a regra só de chuva não ajuda a priorizar ruas sob a mesma chuva. Isso fica para quando houver cadastro e rótulo
  com hora.

## Condições que reabririam a decisão

- O pedido 06 trazer cadastro de drenagem e regra de bombas e comportas, ou o pedido 03 fechar o datum.
- Rótulos com hora mostrarem alagamento sem chuva forte no ponto, por exemplo maré ou rio.
- A validação de 2027 dar "nenhum adotado".

## Emenda (05/12/2026) — onda 19

- **Teste de deixar um ponto de fora** (ADR 0039): a regra "chuva de 6 h ≥ 25 mm" continua difícil de bater. O modelo
  replicável só a superou em Ibura.
- **A R60 ficou muito abaixo nos 4 pontos com rótulo:** Peirce de 0,09 a 0,26, contra 0,68 a 0,94 da regra de 6 h.
  - O rótulo é diário (`projeto-mapi-ai/reports/replicavel/`).
  - Nos eventos de notícia de Ibura, a R60 disparou em 2 de 7 (onda 18).
  - Isso pesa ao fechar os [fechar] do pré-registro de 2027 com o orientador.
  - Nada no pré-registro foi mudado aqui.
