# 0035 — Física dos canais e dos pontos no nível do alerta

- Status: aprovado em modo sombra (Lucas, 29/11: "faça as melhorias necessárias"); aval do orientador pendente
- Data: 2026-11-29
- Decisores: Claude (autor), Lucas
- Tarefa: O16-F13

## Contexto

Na reprodução de 06/02/2023 (ADR 0034), Ibura e o CIn ficaram em SEM_ALERTA com 39 e 47 mm na última hora, e o Derby em
SEM_DADO. O Lucas pediu que o alerta saia da física (chuva, maré, terreno, tamanho e manutenção da galeria) e que os canais
entrem na conta. O balde de hoje assume o caso mais otimista onde falta dado:
- em Ibura, a área é só a da avenida (1.146 m²);
- a galeria entupida tem capacidade 0, sem fonte;
- o fator da maré ignora a carga.

O levantamento dos canais (`docs/estudos/fisica-canais/CANAIS-LEVANTAMENTO.md`: 99 canais, 279 trechos, 103 com leito abaixo da preamar) mostra
Ibura a 13 m de um canal com a rua 5 cm abaixo da margem, e o Derby a 24 m de um canal de maré com comporta.

## Opções consideradas

### A — Completar a física de cada ponto, com fonte, e decidir por critério pré-registrado (escolhida)
Quatro regras: A, captação a montante; B, saída afogada pela carga; C, assoreamento com fonte; D, canal ao lado do ponto como
segundo balde. Desenho em `docs/estudos/fisica-canais/2026-11-29-fisica-ibura-cin-design.md`; pré-registro com 3 emendas, todas
antes de rodar, em `docs/estudos/fisica-canais/PRE-REGISTRO-FISICA-CANAIS.md`. Contra: depende do cadastro do ESIG e do MDT de 2016; bombas e
comportas não têm cadastro.

### B — Alertar pela faixa de incerteza, sem dado novo
Contra: repete o problema dos 27% de tempo em alerta da Fase 4 e esconde a área errada de Ibura.

### C — Índice empírico da Fase 5 na tela
Contra: é estatístico e saiu dos relatos; o Lucas pediu física.

## Decisão

As quatro regras ficam no código (`flood_reg_v3`), com modo por ponto (`mapi.alerta.fisica.pontos`). Cada uma vai para o
nível só onde passou no critério: dias com ALERTA por ano ≤ dias por ano com chuva FORTE no ponto, na reconstrução de
5,17 anos (`projeto-mapi-ai/reports/fase13/RELATORIO.md`):

| Ponto | No nível | Só informa | Efeito na reconstrução |
|---|---|---|---|
| Derby | A, B, C, D | — | sai da revisão; 3,4 dias de ALERTA/ano (FORTE 17,1) |
| CIn | A, C | — | ALERTA 0; ATENÇÃO 43 dias/ano |
| Jaboatão | C | — | sem efeito visível |
| Ibura | C | B, D (passam do limite: 21,5 e 51,3 dias/ano); **A, por decisão minha** | igual a hoje |
| Mascarenhas | — (regras de hoje) | — | igual a hoje (77,6 dias/ano) |

## Consequências

- O Derby é calculado pela primeira vez. No ciclo ao vivo de 29/11 21h48 UTC ficou SEM_ALERTA, com o canal 2,27 m abaixo da
  rua.
- **Conferência** nos dias do catálogo do ADR 0034 (`projeto-mapi-ai/reports/fase13/conferencia.json`; não muda nada):
  - Derby: alerta em 3 de 10 dias com relato e em 4 de 74 sem relato;
  - CIn: ATENÇÃO em 4 de 6 dias com relato, mas também em 34 de 67 sem relato, então não discrimina;
  - Ibura e Mascarenhas: iguais a antes.
- **Para o Lucas decidir:**
  1. Ibura A: o critério aprova, mas a ATENÇÃO iria a 194 dias/ano, o que bate na antimeta do desenho.
  2. Mascarenhas B: a carga reduz o ALERTA de 77,6 para 21,7 dias/ano. O procedimento não previa o caso em que a regra de
     hoje já falha.
- Pendências 28 (cadastro da drenagem da UFPE) e 29 (bombas e comportas), em `docs/pedidos/PENDENCIAS-DE-INFORMACAO.md`.
- Modo sombra: nada disso aparece como alerta oficial. O congelamento da validação de 2027 é até 15/03/2027.

## Condições que reabririam a decisão

- O pedido 06 trouxer bombas e comportas: o canal de Ibura (D) é refeito com a bomba real.
- O cadastro da UFPE trouxer a galeria do CIn: a regra C do CIn sai.
- O orientador pedir outro critério de adoção (por exemplo, que olhe também a ATENÇÃO).

## Emenda 1 (29/11, segunda rodada)

O Lucas pediu "pode aplicar tudo e buscar as informações necessárias". O que mudou, pela emenda 4 do pré-registro (escrita
antes de rodar):
- **Bombas com fonte** (`docs/extratos/bombas-comportas.md`): Av. Recife, 3 bombas, 3 m³/s no total (Preuss et al., 2011;
  Silva Junior e Silva, 2014); Derby–Tacaruna, 6 bombas de 1 m³/s (Silva Junior, 2019; Rezende, 2013). A ATENÇÃO usa uma bomba
  parada.
- **Bacia do Derby** com a margem da janela dobrada: 13,02 km², sem tocar a borda (antes 8,61 km²).
- **Decisões do Lucas**, fora do critério: Ibura A e Mascarenhas B vão para o nível.

Resultado (`projeto-mapi-ai/reports/fase13/RELATORIO.md`, seção "Segunda rodada"):

| Ponto | No nível | Só informa | Efeito na reconstrução |
|---|---|---|---|
| Derby | A, B, C, D | — | ALERTA 9,7 dias/ano (FORTE 17,1) |
| CIn | A, C | — | igual à primeira rodada |
| Jaboatão | C | — | igual |
| Ibura | **A (decisão do Lucas)**, C | B, D (D com a bomba: 23,4 dias/ano, contra FORTE 12,7) | ALERTA 0; ATENÇÃO 194 dias/ano |
| Mascarenhas | **B (decisão do Lucas)** | C | ALERTA de 77,6 para 21,7 dias/ano (FORTE 11,3) |

- Na conferência do catálogo, a ATENÇÃO de Ibura liga em 12 de 12 dias com relato e em 70 de 71 sem relato, então não separa.
  Em Mascarenhas, o ALERTA cai de 10 para 6 dos 12 dias com relato e de 54 para 23 dos 76 sem relato.
- A pendência 29 fica parcial (falta a cota em que as bombas ligam e se Ibura tem comporta). A 28 virou o pedido 11, à UFPE.
- O front passa a mostrar os blocos do canal (com as bombas e a fonte) e da captação. "Análise de local" e "Chuva e maré"
  seguem o instante simulado na reprodução.
