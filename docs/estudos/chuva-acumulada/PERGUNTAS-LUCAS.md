# Onda 21 — perguntas para o Lucas (chuva acumulada)

- Data: 2026-12-14. **Respostas do Lucas de 14/12/2026** marcadas em cada item. Ficam em aberto: X e k com o Prof.
  Paulo e a pergunta nova do item 7. O host está em `HOST-2027.md` (branch `onda21/host-2027`).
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

**Resposta: 6 h.** A justificativa física está no ADR 0051: 6 h é da ordem do tempo de esvaziamento da galeria e do
canal entre duas chuvas. 3 h e 12 h ficam como sensibilidade relatada.

## 2. X e k: de onde vem N_rel, e quanto vale k?

**Resposta (proposta, [fechar] com o Prof. Paulo):**

- N_rel pelo CKAN a até **2 km**: 13 dias em 3,12 anos, ou 4,2 por ano (`frequencia-base.sql`). O Recife todo
  superestima a frequência num ponto só.
- **k = 2.**
- Com G = 6 h, isso dá **X = 90 mm**, que liga 8,2 dias por ano (emenda 2, seção 3, com a curva).
- O texto original da pergunta segue abaixo.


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

**Resposta: "R60 ou R-ACUM" como candidata única.**

- Acertos e falsos alarmes de cada parte são relatados como descrição (emenda 2, seção 5, reescrita).
- Atenção à numeração: a resposta veio como "D1" na numeração da sessão local. Na versão anterior desta emenda, a mesma
  regra era a **D2** ("regra combinada"), e a D1 era o "CSI pareado". Vale o conteúdo, a candidata única "R60 ou R-ACUM".
- **Histórico com X = 90:** a união liga 10,8 dias por ano e em 7,5% dos controles negativos (ia `d1_partes.csv`).


As três estão na emenda 2, seção 5.

- Atenção: a linha de base "chuva em 6 h ≥ 25 mm" da validação também liga nos 5 dias de alagamento (15,6 dias por ano,
  intervalo seco de 3 h; `regras_gap3.csv`, circular). A R-ACUM só vale a pena se ganhar dela também.
- **Recomendação: D1 (CSI pareado, empate fica com a R60).** É a mesma forma da regra que já decide R60 contra o
  alerta único, e não soma falsos alarmes. D2 favorece POD; D3 aceita mais falso alarme.

## 4. Portar o QC da onda 20 para o Java?

**Resposta: a R-ACUM de 2027 é medida pelo pipeline da ia, depois do período, com o código da tag
`validacao-2027-congelada`, a mesma da R60.**

- O QC não é portado para o Java.
- A diferença entre a série da tela (api, sem QC) e a oficial (ia, com QC) está registrada na emenda 2, seção 2.


- A rota da tabela e a R60 usam a série da API, sem o QC da onda 20 (ADRs 0041 a 0047, opção B do ADR 0041).
- Efeito medido no ensaio (`docs/estudos/chuva-acumulada/CONCILIACAO-TABELA.md`, PR #122): horas válidas 95,8% → 99,7%;
  horas médias por ano −10%; eventos que chegam a 40 mm −9%. O pico não muda.
- **Recomendação: não portar antes do congelamento.** Declarar no pré-registro que a série é a da API, sem o QC da onda
  20, e relatar o QC como sensibilidade. Portar mexe no código que vai ser congelado.

## 5. Prazo para fechar a emenda

- O congelamento é antes de 15/03/2027 (`docs/estudos/validacao-2027/CONGELAMENTO-2027.md`). A emenda precisa da contagem
  de N_rel e, se aprovada, do merge dos PRs #122 e #123 antes da tag.
- **Prazo:** o congelamento é **15/03/2027**. A recomendação de fechar até 15/02/2027 é só uma folga de quatro semanas
  antes da tag, não o prazo.

## 6. Fora da emenda

- **06/02/2025, resolvido:** o 128,6 mm e os outros 4 totais de referência saem da janela de 25 h (D−1 15:00 a D 15:00,
  as pontas incluídas). O número a citar é o de 24 h, 120,2 mm (ia `dias_alagamento.csv`, colunas `*_25h`).
- **Feed ao vivo, causa fechada no banco** (`LACUNAS-FEED-AO-VIVO.md`, seção 7, PR #123):
  - 99,2% das horas-estação perdidas caem em paradas da api de mais de 24 h;
  - a api ficou no ar em 23,8% das horas e, no ar, teve 98,7% de leitura;
  - não houve nenhum 429.
  - **Resposta do Lucas (14/12):** ainda não há máquina. Requisitos, opções e proteções em `HOST-2027.md` (branch
    `onda21/host-2027`).

## 7. Pergunta nova: o CKAN tem 0 dias a até 500 m de Ibura

- **O dado:** no CKAN da Defesa Civil (13/05/2021 a 25/06/2024) há 0 dias com alagamento a até 500 m do ponto de Ibura,
  2 a até 1 km, 13 a até 2 km e 18 no Recife todo (`frequencia-base.sql`).
- **Por que importa além do X:** o critério de acerto da validação de 2027 (`docs/estudos/validacao-2027/PRE-REGISTRO-VALIDACAO-2027.md`,
  seções 2 e 3) conta como evento observado o alagamento **a até 500 m** do ponto. Se as fontes de 2027 se parecerem com
  o CKAN, Ibura pode chegar ao fim do período sem nenhum evento observado. Os alagamentos conhecidos estão na Av. Recife,
  na Dom Hélder e na Dois Rios, e não têm coordenada a 500 m.
- **Opções, sem decidir:**
  1. **Raio de 2 km só para Ibura** no critério de acerto, declarado antes. Casa com a frequência-base do X. Contra: um
     raio por ponto, e mais falso acerto por chuva de outro bairro.
  2. **Raio de 2 km para todos os pontos.** É uniforme. Contra: muda o critério de todos e infla o POD onde 500 m já
     funciona.
  3. **O catálogo verificado de Ibura** (`docs/estudos/ibura-v0/CATALOGO-EVENTOS-IBURA.md`: imprensa e prefeitura com
     lugar citado) **como fonte adicional de rótulo em 2027**, com a regra de busca escrita antes e o lugar citado
     geocodificado. Contra: depende da imprensa, e a hora é aproximada.
  4. **Manter 500 m** e aceitar Ibura "não avaliado" se não houver evento. Contra: o ponto que motivou a R-ACUM pode
     ficar sem medida.
- As opções 1 e 3 podem ser somadas. Qualquer uma exige emenda à validação antes de 15/03/2027.
