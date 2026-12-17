# Método — acumulado da modelagem da galeria (janelas, eventos, controle, contexto)

- Data: 2026-12-17. Escrito e commitado **antes** de gerar qualquer número.
- Pedido: prompt do Lucas de 17/12/2026 ("dados do acumulado").
- Base: a série principal da planilha (`METODO.md`, seções 2 a 4; ia PR #50).
- Saída: `docs/extratos/planilha-modelagem/acumulado/` (api).
  - Script: `projeto-mapi-ai/scripts/planilha_acumulado.py`.
  - Contas puras: `projeto-mapi-ai/mapi_ai/acumulado.py`.
  - Testes: `projeto-mapi-ai/tests/test_acumulado.py`.
- DADOS DA REDE OBSERVACIONAL DO CEMADEN/MCTIC.

## 1. Regras gerais

- **Banco:** só `SELECT`, em transação `READ ONLY` (`docker exec mapi-db psql`, `default_transaction_read_only=on`). O script
  não lê o `.env`.
- **Rótulos:** CKAN (alagamento a até 2 km), catálogo do Ibura e `ckanOccurrenceSameDay` só entram nas saídas de
  conferência (seções 6 e 7). Nenhuma janela, nenhum intervalo seco e nenhum limiar sai deles.
  - Os limiares X, Y e Z são os da lista do prompt.
  - O limiar "pareado" (seção 6.4) sai só da distribuição da chuva.
- **ADR 0051:** nada aqui muda o X da R-ACUM. Esses números são descritivos e não podem ser usados para escolher o X.
- **Arquivos congelados:** nenhum arquivo de `docs/estudos/avaliacao-f1/` nem o código da tag
  `validacao-2027-congelada` é tocado.
- **Hora:** tudo em UTC. As colunas `dia_local` usam America/Recife (UTC−3, sem horário de verão no período).
- **Sem chute:** o que falta sai como `[pendente: motivo]`.
- **Citação:** todo CSV com chuva tem a coluna `citacao` = "DADOS DA REDE OBSERVACIONAL DO CEMADEN/MCTIC".
- **SHA-256:** `SHA256SUMS.txt`, no formato do `sha256sum`.

## 2. Série

- **Passos de 10 min:** a série principal da planilha, refeita pelo mesmo código (`mapi_ai/planilha_modelagem.py`).
  - Estação válida mais próxima a cada passo (ADR 0037), a até 5 km.
  - QC `OK` ou `INFO` (ADR 0041).
  - Bloco espalhado por igual nos passos que cobre; bloco sem tamanho ou maior que 60 min sai.
  - Passo sem estação válida = lacuna (não é zero).
- **Pontos:** AV_RECIFE_IBURA, CIN_UFPE, AGAMENON_DERBY, JABOATAO_CENTRO, MASCARENHAS_IMBIRIBEIRA.
- **Período:** horas com fim em (01/09/2021 00:00 UTC; 01/12/2026 00:00 UTC]. As janelas longas do começo ficam vazias
  até terem 90% dos passos.

## 3. Janelas móveis (A.1)

- **Hora com fim em H:** os 6 passos com fim em (H − 1 h, H].
- **Janela de L horas que termina em H:** os 6·L passos com fim em (H − L h, H]. L = 1, 3, 6, 12, 24, 48 e 72.
- **Validade:** a janela vale se ≥ 90% dos passos forem válidos. Em L = 1 isso exige os 6 passos (5/6 = 83%).
- **Valor:** a soma dos passos válidos, **sem reescalar** os que faltam. Se a janela não vale, o valor fica vazio. A coluna
  `frac_valida_L` sai sempre.

## 4. Dias (A.2 e A.3)

**Duas versões de dia:**

- `calendario`: dia local D de 00h às 24h, ou seja (D 03:00 UTC; D+1 03:00 UTC].
- `operacional`: o dia D começa às 07h locais de D e vai até as 07h de D+1, ou seja (D 10:00 UTC; D+1 10:00 UTC]. O rótulo é
  a data em que o dia **começa**.
- Uma hora pertence ao dia que contém o seu fim. É a mesma regra da aba 7 da planilha.

**Por dia e versão:**

- `frac_valida_dia`: passos válidos do dia sobre 144.
- `max3h`, `max6h`, `max12h`: a maior soma móvel de 3, 6 e 12 h entre as janelas válidas que **terminam** dentro do dia. É
  a mesma regra do `max6h_mm` da aba 7. A janela pode começar no dia anterior. O valor só sai se `frac_valida_dia` ≥ 0,9.
- `acum24h`, `acum48h`, `acum72h`: a janela de 24, 48 e 72 h que termina no fim do dia, com a validade da seção 3.
- `ant3d`, `ant5d`, `ant7d` (B.4): a janela de 72, 120 e 168 h que termina no **início** do dia, com a mesma validade.
- `evento_N3`, `evento_N6`, `evento_N12`: o maior acumulado do evento em curso entre as horas do dia (seção 5). O valor
  só sai se `frac_valida_dia` ≥ 0,9.

**Hora do alagamento (A.3).** Só o catálogo do Ibura tem período. O CKAN tem só o dia (`temporal_precision = DAY` em todas
as 225 ocorrências de alagamento). Convenção:

- `manhã` = 09h locais (regra do prompt);
- `tarde` = 15h e `madrugada` = 03h (escolha minha: o meio do período, como no caso de manhã);
- `dia`, `—` e CKAN = sem hora.

Para os alagamentos com hora t: soma de 3, 6, 12, 24 e 48 h até t, com a validade da seção 3. A janela termina na hora
cheia t, pois t cai no fim de uma hora.

**Qual dia operacional é o do alagamento:**

- com hora t: o dia operacional que contém t. Assim, uma manhã às 09h de D cai no dia operacional D, e uma madrugada às
  03h de D cai no dia operacional D − 1;
- sem hora: o dia operacional D, que cobre 17 das 24 h do dia do calendário. Na seção 6 sai também a sensibilidade "sem
  hora → D − 1".

## 5. Eventos (B.1 a B.3)

- **Hora molhada:** hora válida (6 passos) com soma > 0 mm.
  - É a regra do `RainEventDetector` da api, usada pela R-ACUM congelada (`RainTableCalculator.currentEvent`, mínimo
    0,0 mm).
- **Separação:** começa outro evento quando há **N ou mais horas não molhadas seguidas** entre duas horas molhadas. N = 6
  é o valor central (ADR 0051); N = 3 e N = 12 são sensibilidade.
- **Lacuna:** hora inválida conta como não molhada. Ela nunca soma chuva e pode fechar um evento, como no
  `RainEventDetector`. A coluna `horas_invalidas` conta as horas inválidas entre o início e o fim do evento.
- **Sem mínimo de mm por evento**, como na R-ACUM congelada.
- **Por evento:**
  - início: começo da primeira hora molhada;
  - fim: fim da última hora molhada;
  - duração em horas, da primeira à última hora molhada, inclusive;
  - total;
  - maior hora;
  - maior soma de 6 h dentro do evento;
  - horas MODERADA (≥ 5 e < 25,15 mm/h) e FORTE (≥ 25,15 mm/h).
- **Acumulado do evento em curso na hora H:** a soma das horas molhadas do evento, do início até H, para H entre o fim da
  primeira hora e o fim da última hora do evento. Depois do fim do evento e até o próximo, vale 0.
- **Por alagamento (B.3):**
  - O evento é o que contém o instante de referência ou, se nenhum contém, o último que terminou antes dele.
  - O instante de referência é a hora t, se houver, ou o fim do dia local.
  - Saem:
    - o acumulado do evento até a referência;
    - as horas desde o início do evento;
    - as horas desde o fim do evento, se ele já tinha acabado;
    - o total do evento inteiro;
    - se o evento continua depois da referência.
- **Antecedente (B.4):** `ant3d`, `ant5d` e `ant7d` da seção 4, no dia do calendário do alagamento.

## 6. Controle (C)

- **Período:** dias de 01/01/2023 a 30/06/2024, nas duas versões. Jaboatão fica fora, porque a CKAN é só do Recife.
- **Alagamento:** dia com ocorrência CKAN de alagamento a até 2 km do ponto, a mesma regra da aba 7. O catálogo do Ibura
  não tem dia nesse período.
- **Regras (dia em alerta):**
  - `R3`: `max3h` ≥ X;
  - `R6`: `max6h` ≥ X;
  - `EV`: `evento_N6` ≥ Y;
  - `A48`: `acum48h` ≥ Z;
  - `R6|EV`: R6 ≥ X ou EV ≥ Y;
  - `R6|A48`: R6 ≥ X ou A48 ≥ Z.
  - X ∈ {10, 20, 30, 40, 50} mm. Y e Z ∈ {30, 50, 75, 100, 150} mm.
- **Dia sem valor para a regra:** fica fora da conta da regra. Sai `dias_validos` e `alagamentos_sem_valor`.
- **Contas:**
  - alertas, acertos (alerta e alagamento), falsos (alerta sem alagamento) e perdidos (alagamento sem alerta);
  - POD = acertos / (acertos + perdidos);
  - FAR = falsos / alertas.
- **Faixa de 95%:** Clopper–Pearson (a mesma do ADR 0051), para POD e para FAR.
- **Pareado (C.4):** para cada X de R6 com k alertas, o limiar de EV (e de A48) que dá o mesmo número de alertas. Esse
  limiar é o k-ésimo maior valor da métrica nos dias válidos; um empate pode dar alguns alertas a mais, e sai o número
  real. O limiar sai da chuva, não do rótulo.
- **Diferença:** só se declara diferença entre duas regras quando as faixas de 95% de POD, ou as de FAR, **não se
  sobrepõem**. Caso contrário: "não dá para separar com esta amostra".
- **Versões:** `calendario`, `operacional` e `operacional_semhora_d-1` (sensibilidade da seção 4).

## 7. Contexto de cada alagamento (D)

- **Linhas:** as 53 linhas da aba 7 da planilha (CKAN a 2 km nos 4 pontos do Recife e catálogo do Ibura), na mesma
  ordem.
- **Colunas:**
  - dia, fonte, confiabilidade e período;
  - hora de referência;
  - os valores das seções 4 e 5 nas duas versões de dia;
  - preamar máxima do dia local;
  - preamar mais próxima do instante de referência (tábua DHN do banco, extremos `DHN_TABUA_PE02` e `TABUAMARE_PE02`).
    Sem hora, a referência é o fim da maior soma de 60 min do dia, como na aba 7. A coluna `referencia_preamar` diz qual
    foi usada;
  - estado das bombas.
- **Bombas** (busca só de leitura, feita em 17/12/2026, antes de rodar):
  - o banco não tem tabela de operação ou falha de bombas: nenhum nome com pump, bomb, oper, fail, falha ou incident;
  - em `docs/`, o único registro é o do catálogo: 11/07/2022, pane nas 3 bombas, citada pela imprensa e não aberta na
    fonte primária;
  - o pedido 12 (`docs/pedidos/12-lai-emlurb-operacao-bombas-av-recife.md`) é rascunho, não enviado;
  - nada há sobre o Derby;
  - todas as outras linhas ficam `[pendente: pedido 12 à EMLURB]`.
- **Marcação à mão:** os dias do catálogo fora do período da CKAN (2021, 2022, 2025, 2026) levam a coluna
  `fonte_manual`, com a fonte que o catálogo cita.

## 8. Alagamentos de manhã (pergunta do fim)

- **Entram:** os alagamentos com hora de manhã ou de madrugada.
- **"Muda de explicação":** a faixa da `max6h` (< 10, 10–20, 20–30, 30–40, 40–50, ≥ 50 mm) muda entre o dia do calendário
  e o dia operacional do alagamento (seção 4).
- **Também sai:** a mesma conta para `evento_N6`, nas faixas de Y.
- 15/05/2025 está como "dia" no catálogo. Fica sem hora, embora o prompt o cite entre os de manhã.

## 9. Desvios

- **Dia operacional.** "De 07h às 07h" não diz a que data o dia pertence. Rotulei pelo início e casei o alagamento com
  hora pelo instante. Consequência: um alagamento às 09h fica num dia operacional que começa às 07h. A chuva da noite
  anterior só entra por janelas de 6 h ou mais e pelo acumulado do evento. O dia rotulado pelo fim (07h de D − 1 a 07h
  de D) é a sensibilidade "sem hora → D − 1" da seção 6.
- **Horas de tarde e madrugada** (15h e 03h): escolha minha. O prompt só fixa a da manhã.
- **Evento sem mínimo de 1,0 mm**, como pede o prompt e como faz a R-ACUM congelada. O ADR 0017, ainda proposto, pede
  esse mínimo.
- **Hora molhada > 0 mm**, como no `RainEventDetector`. O estudo da onda 21 em Python (`analysis/chuva-acumulada`) usava
  ≥ 0,2 mm.
- **Faixa de 95%:** Clopper–Pearson, entre as duas que o prompt permite, para casar com o ADR 0051.

## 10. Emendas

### Emenda 1 (17/12/2026, depois da primeira rodada): o evento fica aberto até fechar

- **O que mudou (seção 5):** depois da última hora molhada, o acumulado do evento em curso segue valendo o total do
  evento até completar N horas não molhadas. Só então vale 0. Antes, valia 0 logo depois da última hora molhada.
  - Em B.3 sai a coluna `evento_aberto_na_ref`, que diz se a referência caiu antes de o evento fechar.
- **Motivo:** a seção 5 diz seguir a R-ACUM congelada. O `RainTableCalculator.currentEvent` mantém o evento "em curso"
  enquanto houver menos de N horas não molhadas depois da última molhada. A versão anterior divergia dessa regra.
  - Vi a divergência ao conferir 24/04/2026 no Ibura. A chuva da noite terminou antes das 07h, o evento ainda estava
    aberto, e o dia operacional dava 0,8 mm.
  - A correção vem do código congelado, não do rótulo. Nenhum limiar muda.

### Emenda 2 (17/12/2026, depois da primeira rodada): preamar a até 12 h

- **O que mudou (seção 7):** a preamar mais próxima só vale se estiver a até 12 h da referência. Se não, fica
  `[pendente]`.
- **Motivo:** 11/04/2021 fica antes do início da tábua no banco, e a "mais próxima" caía meses depois. É defeito de
  borda, não regra nova.
