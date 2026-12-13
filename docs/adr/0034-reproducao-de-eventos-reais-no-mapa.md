# 0034 — Reprodução de eventos reais no mapa (simulação sem gravar)

- Status: aprovado (pedido do Lucas em 2026-11-28: "um endpoint que eu consiga simular as chuvas acontecendo nos sensores com
  dados que realmente existem como relato de alagamento e não alagamento para conseguir testar sem necessariamente estar
  chovendo para conseguir ver a atualização no mapa")
- Data: 2026-11-28
- Decisores: Claude (autor), Lucas
- Tarefa: O16-F12

## Contexto

Em novembro quase não chove no Recife: desde 21/11 os pluviômetros perto dos pontos marcaram 0 mm, e o alerta fica em "sem
alerta" com 0 cm. Não há como ver o mapa reagir. A reprise de 17/11 (ALERTA-E4) já reproduz 5 eventos reais, mas só num
teste de integração (`ReprisaEventosIT`, relógio injetado, banco de teste), sem rota no sistema no ar.

## Opções consideradas

### A — Injetar leituras falsas na coleta ao vivo
Contra: mistura dado inventado com o real nas tabelas que a validação de 2027 vai usar; viola a regra 1 do prompt de 22/11.

### B — Trocar o relógio do sistema inteiro
Contra: o ciclo grava estados, transições e o `flood_forecast_point`; tudo sairia com hora errada.

### C — Caminho paralelo, só leitura, no instante simulado (escolhida)
Cada passo pega a chuva medida já gravada (PED do Cemaden) até o instante simulado, monta a entrada do alerta único **pela
mesma função do ciclo** e chama a mesma IA com `issued_at` e `now` nesse instante. O resultado fica em memória e o mapa lê
por uma rota própria.

## Decisão

1. **Rotas (só ADMIN, em `/api/admin/simulacao`):** `GET /eventos` (catálogo), `POST` (começa: `eventoId` ou `inicio`/`fim`
   até 36 h; `passoSegundos` de 1 a 30, padrão 2), `GET` (estado), `DELETE` (para). Uma sessão por vez.
2. **Catálogo por regras já escritas antes (nenhum número novo):**
   - `COM_RELATO`: dia com relato da Defesa Civil a até **2 km** do ponto (raio da calibração inversa,
     `docs/estudos/capacidade-galeria/PRE-REGISTRO-CALIBRACAO-INVERSA.md`; `mapi_ai/calibracao.py`, `RAIO_KM = 2.0`). São dias de calibração: já foram
     olhados e nunca validam.
   - `SEM_RELATO`: a regra dos controles negativos do mesmo pré-registro: 15 a 40 mm medidos no ponto, série completa do dia
     (blocos cobrindo ≥ 95% do dia na estação), sem relato a até 2 km. Ordenados pela chuva; os 200 primeiros.
   - `REPRISE`: os 5 eventos da reprise de 17/11 (`projeto-mapi-ai/data/reprise/events.json`), fora de qualquer validação.
   - Janela de um dia: de 3 h antes da primeira chuva (≥ 0,2 mm em 10 min) a 3 h depois da última, nas estações a até 5 km
     dos pontos do dia; até 36 h.
3. **Mesma conta do ao vivo:** `AlertaCycleService.entradaAlertaUnico` (série contínua desde a última lacuna, terreno, maré
   do horizonte, limpeza) e `FloodForecastService.simulate`; a montagem da entrada foi extraída do ciclo para os dois usarem
   o mesmo código. Diferenças declaradas: sem o filtro do controle de qualidade ao vivo (dia passado já passou pela checagem
   da PED); Open-Meteo só pelo que está gravado (nunca a rodada de hoje para um instante passado); dias desde a última
   limpeza contados a partir de hoje (a limpeza só informa).
4. **Nada é gravado:** nem `flood_forecast_point`, nem estados do ciclo, nem o relatório semanal. A chuva usada é só a da PED
   (a coleta ao vivo só existe desde 08/11/2026 e somar as duas na mesma estação contaria em dobro).
5. **Front:** ferramenta "Simular evento real" no mapa (só ADMIN). Com a reprodução ligada, os ganchos dos pontos e da chuva
   medida devolvem o instante simulado, e uma faixa fixa "SIMULAÇÃO" aparece em qualquer tela com a hora simulada e o botão
   para voltar ao ao vivo.

## Consequências

- Dá para ver o mapa reagir a chuva real sem esperar chover, com o mesmo alerta que está no ar.
- Olhar o alerta nos dias do catálogo não muda nenhum parâmetro: são dias de calibração ou da reprise, já gastos.
- Carga: 5 chamadas à IA por passo; com 2 s por passo, ~2,5 chamadas por segundo enquanto a reprodução roda.

## Condições que reabririam a decisão

- Validação de 2027 em curso: a reprodução não pode tocar dias do período nem o armazenamento lacrado (o catálogo só lê a
  Defesa Civil já carregada e a PED).
- Pluviômetros da Prefeitura entrarem na chuva do ponto: a reprodução passa a usá-los pela mesma regra.
