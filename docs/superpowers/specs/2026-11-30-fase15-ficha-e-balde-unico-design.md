# Fase 15 — ficha automática por ponto e balde único, com Ibura como piloto (desenho)

- Status: aprovado pelo Lucas em 30/11 ("Fase 15, chuva primeiro"), na forma da seção 4.
- Data: 2026-11-30 · Tarefa: O16-F15
- Pedido: tarefa "balde genérico do MAPi, com Ibura como piloto", colada pelo Lucas em 30/11. As seções 1 a 8 dela são o
  pedido. Este documento registra o que muda em relação a ela e por quê.

## 1. Intenção

- **Um só modelo e uma só equação para todos os pontos:**
  - uma ficha por ponto, gerada por script a partir de dados abertos;
  - um único parâmetro calibrado por ponto, C_ef (a capacidade efetiva do gargalo);
  - os fatores incertos entram como cenários com data de validade, nunca somados.
- **Ibura é o piloto.** Só se replica depois do portão (seção 5 do pedido).

## 2. O que substitui da Fase 14 (decisão do Lucas, 30/11)

- **Parâmetro por ponto:** a Fase 14 proibia (`2026-11-30-balde-generico-design.md`, antimetas). A Fase 15 permite um único:
  C_ef.
- **Maré no núcleo:** a emenda 1 do `PRE-REGISTRO-BALDE-GENERICO.md` tirou a maré do núcleo. Na Fase 15, a regra B (carga
  com a soleira do cadastro) fica sempre ligada.
- **O que continua valendo:** o ADR 0036 (resultado da Fase 14) e os números dele são histórico.

## 3. Achados da leitura que mudam o pedido

1. **Chuva de 06/02/2023 em Ibura:**
   - os 115,5 mm do catálogo são o total da estação **mais chuvosa** a até 5 km (`SimulacaoRepository.chuvaDiaria`);
   - a estação válida mais próxima, a 0,70 km, mediu 98,4 mm.
   - Aceite da seção 3: a série nova perto de **98 mm**, não de 115,5.
2. **O máximo é decisão registrada:** o ADR 0022 escolheu o maior valor entre as válidas. A troca vem em ADR novo, com o
   método antigo atrás de configuração.
3. **A chuva prevista do `rain_v1` também mira o maior acumulado entre as estações a até 5 km** (`features.point_targets`).
   - Trocar só a série medida muda o estado do balde, não a projeção.
   - Por isso a checagem do portão usa a **chuva medida** como projeção (seção 4.6 do pedido).
   - Re-treinar o `rain_v1` com o alvo novo fica para depois do portão.
4. **Rótulos:**
   - os 18 dias da Defesa Civil (2021–2024) são dado de calibração, nunca de validação (regra 1 da onda 16;
     `PRE-REGISTRO-CALIBRACAO-INVERSA.md`). Já foram cruzados com o modelo em 11/10 (`PRE-REGISTRO-AVALIACAO.md`, etapa 2);
   - o lacrado é o armazenamento da validação de 2027, que não se abre;
   - a Central 156 não tem relato de alagamento;
   - a calibração por frequência (4.4) e a conferência (4.6) não podem usar os mesmos dias. O pré-registro da Fase 15 escolhe
     uma das duas.
5. **C_ef por ponto já foi tentado.** A calibração inversa da Fase 4.3 não adotou nenhum κ (`reports/calibracao`), mas usava
   a área antiga de Ibura, 1.146 m².
6. **Risco do portão 2 em Ibura:** na Fase 13, com a série antiga, A+B deu 112,6 dias de ALERTA por ano e D sozinho 23,4,
   contra 12,7 de chuva forte. A série nova muda os dois lados. Por isso a checagem vem antes da ficha.

## 4. Ordem combinada

1. **Etapa chuva** (branch `onda16/fase15-chuva`):
   - glossário;
   - métodos "mais próxima válida" e "média ponderada pelo inverso da distância" no compositor da série de 10 min, atrás de
     configuração. O padrão continua MAXIMO, e o alerta no ar não muda;
   - ADR do método;
   - série nova dos 5 pontos e dias de chuva forte recalculados.
2. **Checagem do portão de Ibura sem rótulo:** o motor da Fase 13 com a série nova e a chuva medida como projeção, para A+B,
   A+B+D e D, com C_ef nas pontas da faixa. O resultado volta ao Lucas antes da ficha e do modo genérico.
3. Depois disso: pré-registro da Fase 15, a ficha (4.1), o modo genérico (4.2 e 4.3), a calibração (4.4), as sensibilidades
   e as métricas (4.5 e 4.6), o portão e a replicação, como no pedido.

## 4.1 Resultado da checagem e troca do piloto (30/11)

- **Ibura** (`projeto-mapi-ai/reports/fase15/checagem_ibura.md`): não passa no portão 2 com A + B (piso de cerca de 39 dias de
  ALERTA por ano) nem com A + D (cerca de 16), contra 4,45 dias de chuva forte. O resultado da maré cabe no erro do datum
  (±0,37 m).
- **Troca do piloto:** o Lucas escolheu Mascarenhas ("opção a"). Ibura espera os pedidos 03 (datum) e 06 (bombas e comporta).
- **Mascarenhas** (`checagem_mascarenhas.md`): também não passa. No melhor caso, com o cano do cadastro no máximo
  (27,6 mm/h), A + B dá 9,7 dias de ALERTA por ano, contra 3,24 de chuva forte, e C_ef acima do cano não muda nada.
  - O balde com depressão pequena (113 m³ até 15 cm acima da rua) responde a picos de 10 min (19,25 dias por ano com ≥ 4,6 mm
    em 10 min).
  - O portão compara com chuva forte de 60 min.
- **Pela seção 5 do pedido, a fase para aqui e volta ao Lucas.** Ficha, modo genérico e calibração não começaram.
- **Decisão do Lucas (30/11, "opção 1"):** a regra só de chuva vira candidata a alerta principal na validação de 2027
  (`docs/PRE-REGISTRO-REGRA-SO-CHUVA-2027.md`, ADR 0038), e o balde fica como explicação. A Fase 15 termina sem ficha nem
  modo genérico.

## 5. Restrições

- Nada no ar muda sem decisão do Lucas. Modo novo e método novo ficam atrás de configuração, com o padrão de hoje.
- Valor sem fonte entra como "estimado", com faixa, ou fica de fora.
- Decisão difícil de desfazer, ou que mexe em pré-registro, volta ao Lucas.
