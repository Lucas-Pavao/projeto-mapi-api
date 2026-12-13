# Bombas e comportas dos canais ao lado dos pontos (pendência 29)

- Levantado em 29/11/2026 (Fase 13, emenda 4 do `docs/estudos/fisica-canais/PRE-REGISTRO-FISICA-CANAIS.md`), depois do pedido do Lucas: "pode
  aplicar tudo e buscar as informações necessárias".
- O cadastro do ESIG não traz bombas e só traz comporta no Canal Derby–Tacaruna (`docs/estudos/fisica-canais/CANAIS-LEVANTAMENTO.md`). Os valores
  abaixo vêm da literatura, não da EMLURB. O pedido 06 (item 4) continua necessário para a cota de operação e a regra de
  operação.
- Tabela que o pipeline lê: `docs/extratos/bombas-comportas.csv`.

## Fontes lidas

| Arquivo (baixado em 29/11/2026) | SHA-256 | O que diz |
|---|---|---|
| Preuss, Silva, Braga e Cabral (2011). *Adequação estrutural e ambiental para a drenagem urbana sustentável: o caso do Recife, Pernambuco.* XIX Simpósio Brasileiro de Recursos Hídricos, ABRHidro. `files.abrhidro.org.br/Eventos/Trabalhos/153/a9c070e1…c87.pdf` | `684f1290…a252` | p. 5, citando Alencar (2011, capacitação da EMLURB): "o sistema de comportas implantado nas duas extremidades do canal Derby-Tacaruna, visando proteger a Avenida Agamenon Magalhães dos fenômenos de alagamento que ocorriam em condições de alta maré"; "a drenagem forçada, na avenida Recife, onde são utilizadas três bombas com capacidade total de vazão de 3 m3/s, as quais efetuam o recalque das águas pluviais" |
| Silva Junior, M. A. B. (2019). Aula de Saneamento Ambiental Urbano, 14/05/2019 (slides). `pecpoli.com.br/…/Aula%20SAU%2014.05.2019.pdf` | `4595536a…9cbc` | slide 25, tabela "Principais intervenções na drenagem realizadas pela PCR" (adaptada de Silva Junior e Silva, 2014): "Sistema de comportas do canal Derby-Tacaruna", R$ 850.000,00, "Maré alta de 2,20m"; "Sistema de bombeamento na Avenida Recife", R$ 1.800.000,00, "Vazão de 3 m³/s". Na mesma página, com foto do acervo pessoal e Rezende (2013): "Sistema de drenagem forçada no canal Derby-Tacaruna composto por 06 bombas (1m³/s p/ bomba)" |

Não li na íntegra (só o trecho devolvido pela busca; `www2.recife.pe.gov.br` recusou a conexão em 29/11):
- Prefeitura do Recife, Ação Inverno 2026 (`www2.recife.pe.gov.br/node/300130`): a requalificação da microdrenagem da via e o
  "aumento da capacidade da estação de bombeamento na entrada do Ibura". Isso confirma que a estação existe perto do ponto,
  mas não dá número novo. A obra não consta como concluída.
- EMLURB, página "Drenagem" (`emlurb.recife.pe.gov.br/drenagem-1`, certificado TLS incompleto): automação das "estações de
  bombeamento da Rua da Aurora, Ipsep e comportas Agamenon I e II".

## Valores adotados

| Ponto | Canal | Bombas | Central (ALERTA) | Pessimista (ATENÇÃO) | Comporta |
|---|---|---|---|---|---|
| Ibura | Canal Cabeceira do Aeroporto / Av. Recife | 3 bombas, 3 m³/s no total (Preuss et al., 2011; Silva Junior e Silva, 2014) | 3,0 m³/s | 2,0 m³/s (uma bomba parada) | presumida pela cota, sem fonte |
| Derby | Canal Derby–Tacaruna | 6 bombas de 1 m³/s (Silva Junior, 2019; Rezende, 2013) | 6,0 m³/s | 5,0 m³/s (uma bomba parada) | cadastro do ESIG e Preuss et al. (2011): nas duas extremidades |

- **Pessimista = uma bomba parada.** É a verificação usual de estação de bombeamento com reserva (N−1). Essa escolha é
  minha, não da fonte. Ela não cobre falta de energia em todas as bombas ao mesmo tempo.
- **Ibura:** as fontes dizem "na avenida Recife", sem o local exato. Assumo que a estação drena o canal ao lado do ponto,
  pela notícia de 2026 ("na entrada do Ibura"). Se ela estiver em outro trecho da avenida, o efeito no ponto é menor.
- **Data:** os números são de 2011 a 2014. A ampliação anunciada em 2026 não entra até ter número e data de conclusão.
- **Cota de operação:** nenhuma fonte dá a cota em que as bombas ligam. O modelo liga a bomba sempre que há água acima da
  base do canal, o que é otimista.
