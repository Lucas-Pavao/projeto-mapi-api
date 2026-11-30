# Limiares e contagens que dependem da série de chuva do ponto (bloco A2, 30/11/2026)

- **Mudança:** o ADR 0037 troca a chuva do ponto de 10 min de `MAXIMO` (maior valor entre as estações válidas a até 5 km, a
  cada passo) para `MAIS_PROXIMA` (estação válida mais próxima).
- **Pergunta:** quais números do MAPi foram fixados ou contados com a série `MAXIMO`, se mudam e o que fazer com cada um.
- **Nada foi mudado.** Cada recomendação espera a decisão do Lucas.
- **Fonte das frequências:** as séries de 01/09/2021 a 01/11/2026, na posição atual dos pontos
  (`projeto-mapi-ai/data/chuva_ponto/`, exportadas da API `e6cbdf3`). Conta feita em 30/11 sobre essas séries.

## 1. Quanto a série muda (dias por ano, máximo → mais próxima)

| Ponto | Chuva forte (60 min ≥ 25,15 mm) | 6 h ≥ 25 mm | 1 h ≥ 5 mm | Dia com 15 a 40 mm | 10 min ≥ 20,9 mm |
|---|---|---|---|---|---|
| Ibura | 12,73 → 4,45 | 44,7 → 16,6 | 105,5 → 58,0 | 55,6 → 29,3 | 0 → 0 |
| CIn | 16,92 → 4,08 | 51,9 → 20,2 | 117,0 → 60,9 | 57,4 → 27,0 | 0 → 0 |
| Derby | 15,97 → 3,94 | 45,9 → 15,8 | 111,0 → 56,8 | 53,0 → 25,0 | 0 → 0 |
| Jaboatão | 9,92 → 4,56 | 32,7 → 19,8 | 86,5 → 64,3 | 47,4 → 33,5 | 0,2 → 0,2 |
| Mascarenhas | 9,52 → 3,24 | 36,3 → 13,8 | 94,2 → 51,7 | 47,2 → 28,0 | 0 → 0 |

## 2. Cada número

| # | Número | De onde veio | Série com que foi fixado | Muda com a série nova? | Recomendação |
|---|---|---|---|---|---|
| 1 | Chuva forte: 25,15 mm em 60 min | ADR 0017: 0,5 × IDF de 1 h e 1 ano | nenhuma (IDF) | **o valor não muda**; a frequência cai cerca de 3× | manter |
| 2 | `ALERTA` medido do `rain_alert`: 20,9 mm em 10 min | ADR 0026: IDF TR 5 anos, Te 10 min | nenhuma (IDF) | o valor não muda; quase nunca acontece em nenhuma das séries | manter; registrar que, na prática, o nível medido do `rain_alert` não dispara |
| 3 | `L_liga` = 0,1055 e `L_desliga` = 0,0316 do `rain_alert` (R-prev) | maior CSI na validação do `rain_v1` (`models/v4/rain/metadata.json`; `reports/rain_v1b/regras_alerta.json`) | alvo do `rain_v1` = maior acumulado entre estações (`features.point_targets`) | **muda junto com o modelo**; o `rain_v1` no ar não muda | manter no `rain_v1`; o modelo novo do bloco B escolhe os dele na validação |
| 4 | Critério de adoção das regras da Fase 13 por ponto: dias de ALERTA por ano ≤ dias de chuva forte por ano | `PRE-REGISTRO-FISICA-CANAIS.md`; modos no `application.yml` | `MAXIMO`, na posição antiga em Derby, Jaboatão e Mascarenhas (Derby 17,08; Jaboatão 11,84; Mascarenhas 11,25; Ibura 12,73; CIn 16,92) | **muda**: a régua cai para 3,2 a 4,6 dias por ano, e o lado do ALERTA também cai | refazer no bloco D sem mudar parâmetro e só então decidir se algum modo muda; até lá, os modos ficam |
| 5 | Portão da Fase 15: ALERTA ≤ chuva forte e ALERTA ou ATENÇÃO ≤ 2 × chuva forte | pedido da Fase 15 | já calculado nas duas séries (`reports/fase15/`) | já refeito | nenhuma; a Fase 15 terminou (ADR 0038) |
| 6 | Linha de base de 2027: "chuva medida em 6 h ≥ 25 mm" | `PRE-REGISTRO-VALIDACAO-2027.md`, seção 5 | não diz a série | valor igual; frequência cai cerca de 2,5× | **escrever na emenda do bloco C que a série é `MAIS_PROXIMA`** |
| 7 | Persistência de 2027: "choveu ≥ 5 mm na última hora" [fechar] | idem | não diz a série | valor igual; frequência cai cerca de 1,8× | idem, e fechar o limiar já com a série nova |
| 8 | Controles negativos de 2027: ponto-dia com 15 a 40 mm medidos e sem ocorrência | `PRE-REGISTRO-VALIDACAO-2027.md`, seção 3 | não diz a série | **muda o conjunto de dias** (cerca de metade) | escrever na emenda do bloco C que a série é `MAIS_PROXIMA` |
| 9 | Controles negativos do catálogo do ADR 0034 (15 a 40 mm) | `SimulacaoRepository.chuvaDiaria`: total do dia da estação **mais chuvosa** | uma terceira regra (máximo por dia, não por passo) | não muda sozinho, porque é outra conta | deixar como está (dias de calibração já olhados); anotar a regra no ADR 0034 |
| 10 | Hora molhada da latência: chuva de 60 min ≥ 0,2 mm | `AlertaProperties.Latency.wetHourMm` | série do ciclo | muda pouco (limiar baixo) | manter; a coluna `rain_method` (V50) separa antes e depois |
| 11 | Dia molhado do relatório de latência: ≥ 10 mm | `AlertaConferenciaServiceImpl.WET_DAY_MM`; usa a assinatura antiga do compositor (`MAXIMO`) | `MAXIMO`, fixo no código | não muda com a configuração | manter no `MAXIMO` (é só para escolher dias de relatório) ou passar para a configuração; decisão menor |
| 12 | Conferência diária: eventos de chuva forte e episódios | `alert_daily_check` | a da configuração | **muda**: a contagem cai a partir da troca | separar antes e depois pela data do implante; o relatório semanal deve dizer a quebra |
| 13 | Chuva medida horária do ponto (card 3/6/24 h, eventos, `point_rain_hourly`) | `PointRainComposer` (ADR 0022) | `MAXIMO` por hora | **não foi trocada**: o ADR 0037 só mexeu na série de 10 min | decidir se o horário também passa para a mais próxima; enquanto isso, o card mostra mais chuva que a usada no alerta |
| 14 | Capacidade em faixa, lâmina de 15 cm, TR e Te do balde | ADR 0030, 0032 e 0035; IDF e cadastro | nenhuma | o valor não muda; a frequência de ALERTA do balde cai | manter (o balde é explicação, ADR 0038) |

## 3. Pontos que pedem decisão

1. **Itens 6, 7 e 8:** fixar `MAIS_PROXIMA` como a série das linhas de base e dos controles negativos de 2027. Isso entra na
   emenda do bloco C.
2. **Item 13:** trocar também a série horária do ponto (card, eventos), para a tela não mostrar mais chuva do que o alerta usa.
3. **Item 4:** confirmar que os modos da Fase 13 ficam como estão até o bloco D refazer as contas.
4. **Item 11:** manter o dia molhado da latência no `MAXIMO` ou passar para a configuração.

## 4. Decisões do Lucas (30/11/2026)

1. **Itens 6, 7 e 8:** as linhas de base ("6 h ≥ 25 mm", persistência) e os dias de controle de 2027 usam `MAIS_PROXIMA`. A
   emenda do bloco C declara a redução dos dias de controle em números e o efeito no mínimo de 10 eventos. `MAXIMO` fica só
   como sensibilidade relatada.
2. **Item 13:** a série horária (card de 3/6/24 h e eventos) também passa para `MAIS_PROXIMA`. Antes, a lista de quem consome
   essa série vai para o Lucas. O catálogo usado nas Fases 13 a 15 não é reescrito: a versão nova fica ao lado, com a quebra
   datada, e o card mostra a estação usada e a distância.
3. **Item 4:** os modos da Fase 13 ficam até o bloco D. O relatório semanal traz a nota "modos escolhidos com MAXIMO e, em
   3 pontos, na posição antiga" (`ShadowWeeklyReportServiceImpl.NOTA_MODOS`).
4. **Item 11:** o dia molhado do relatório de latência fica em `MAXIMO`. A escolha está comentada no código
   (`AlertaConferenciaServiceImpl.WET_DAY_MM`) e escrita no relatório semanal (`NOTA_LATENCIA`).
