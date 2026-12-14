# Onda 21 — perguntas para o Lucas (chuva acumulada)

- Data: 2026-12-14. Nada aqui foi decidido; cada item tem uma recomendação e de onde ela vem.
- Contexto: emenda 2 do `docs/PRE-REGISTRO-REGRA-SO-CHUVA-2027.md` e ADR 0051 (rascunhos, PR `onda21/emenda-2027`).
- Números da série de Ibura de 01/09/2021 a 16/11/2026 (`MAIS_PROXIMA` com o QC da onda 20; ia
  `analysis/chuva-acumulada/saida/`).

## 1. Intervalo seco do evento: 3, 6 ou 12 h?

| | 3 h | 6 h | 12 h | Fonte |
|---|---:|---:|---:|---|
| Eventos por ano (sem mínimo) | 332,3 | 235,5 | 159,3 | `sensibilidade_intervalo_seco.csv` |
| Eventos por ano (mínimo 1 mm) | 187,4 | 152,7 | 116,0 | idem |
| Dias por ano com acumulado ≥ 40 mm | 16,8 | 22,1 | 31,7 | `curva_x.csv` |

- A taxa de chegada cai 52% de 3 para 12 h (38% com mínimo de 1 mm). Passa dos 30% do ADR 0017: a escolha precisa de
  justificativa física (`teste_adr0017.json`).
- **Recomendação: 6 h.** O canal que drena Ibura tem saída controlada pela maré; meia maré semidiurna (M2, 12,42 h) dura
  ~6 h, então chuva separada por menos de 6 h cai, em geral, sobre a mesma maré cheia. O tempo de esvaziamento do canal
  é [sem fonte].

## 2. X e k: de onde vem N_rel, e quanto vale k?

- X sai da frequência: X = menor valor com dias por ano ≤ k × N_rel (emenda 2, seção 3).
- **Falta escolher a fonte de N_rel** entre as da seção 3 da validação. Hoje só há candidatas com problema:
  - Dados Vivos da SEDEC: parados desde 29/03/2023 (`docs/extratos/ckan-dados-vivos.md`); daria N_rel de 2021–2023;
  - respostas dos pedidos 05 (Defesa Civil) e 07 (Bombeiros): não chegaram;
  - imprensa: precisa de regra escrita de busca.
- O catálogo do ADR 0034 (12 dias em ~4,7 anos, 2,6 por ano) não é fonte da seção 3; serve só de ordem de grandeza.
- Com G = 6 h: alvo de 5 dias por ano dá X = 120 mm; 8 dá 95; 10 dá 80; 15 dá 55; 20 dá 45; 25 dá 40.
- **Recomendação:** N_rel pela SEDEC de 2021–2023 (a única com hora e lugar), contado a 500 m, e k = 3. Com N_rel perto
  de 2,6, o alvo fica em ~8 dias por ano e X em ~95 mm. Isso ainda precisa da contagem real, que não foi feita.

## 3. Regra de decisão entre R60 e R-ACUM: D1, D2 ou D3?

As três estão na emenda 2, seção 5.

- Atenção: a linha de base "chuva em 6 h ≥ 25 mm" da validação também liga nos 5 dias de alagamento (15,6 dias por ano,
  intervalo seco de 3 h; `regras_gap3.csv`, circular). A R-ACUM só vale a pena se ganhar dela também.
- **Recomendação: D1 (CSI pareado, empate fica com a R60).** É a mesma forma da regra que já decide R60 contra o
  alerta único, e não soma falsos alarmes. D2 favorece POD; D3 aceita mais falso alarme.

## 4. Portar o QC da onda 20 para o Java?

- A rota da tabela e a R60 usam a série da API, sem o QC da onda 20 (ADRs 0041 a 0047, opção B do ADR 0041).
- Efeito medido no ensaio (`docs/estudos/chuva-acumulada/CONCILIACAO-TABELA.md`, PR #122): horas válidas 95,8% → 99,7%;
  horas médias por ano −10%; eventos que chegam a 40 mm −9%. O pico não muda.
- **Recomendação: não portar antes do congelamento.** Declarar no pré-registro que a série é a da API, sem o QC da onda
  20, e relatar o QC como sensibilidade. Portar mexe no código que vai ser congelado.

## 5. Prazo para fechar a emenda

- O congelamento é antes de 15/03/2027 (`docs/estudos/validacao-2027/CONGELAMENTO-2027.md`). A emenda precisa da contagem
  de N_rel e, se aprovada, do merge dos PRs #122 e #123 antes da tag.
- **Recomendação: fechar G, k, N_rel e a regra de decisão até 15/02/2027**, quatro semanas antes da tag.

## 6. Fora da emenda

- **06/02/2025:** a referência diz 128,6 mm em 24 h; a fase 0 dá 120,2 mm (só Imbiribeira, 144 leituras, igual com e
  sem QC; nenhuma janela de 24 h com fim entre 10h e 21h UTC chega a 128,6). De onde veio o 128,6?
- **Feed ao vivo:** as paradas registradas da pilha no notebook explicam parte das ~45% de horas sem feed ao vivo
  (`docs/estudos/chuva-acumulada/LACUNAS-FEED-AO-VIVO.md`, PR #123). Durante 2027, cada parada vira "não avaliado".
  Vale manter a pilha num computador que não desliga?
