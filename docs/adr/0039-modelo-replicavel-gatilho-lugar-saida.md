# 0039 — Modelo replicável: gatilho × lugar × saída

- Status: **rejeitado como alerta pelo critério pré-registrado** (05/12/2026: 2 de 4 pontos com rótulo, contra 3 exigidos). A
  receita da ficha (etapa 1) e o resultado da suscetibilidade (etapa 3) ficam como achado e ferramenta
- Data: 2026-12-05
- Decisores: Claude (autor), Lucas; orientador (pendente)
- Tarefa: O19-E0. Desenho: `docs/estudos/modelo-replicavel/2026-12-05-modelo-replicavel-design.md`

## Contexto

- O alerta de hoje e o balde variam de ponto para ponto: cano do cadastro, bomba, comporta e revisão manual do terreno. Levar
  o MAPi a um sexto ponto exige levantar tudo de novo (ADR 0036, Contexto).
- **Balde genérico, um parâmetro físico global ajustado em Ibura** (ADR 0036):
  - com maré, 107,7 a 160,9 dias de ALERTA por ano em Ibura;
  - sem maré, só i_eq = 130 mm/h cumpriu as condições, e o núcleo não deu ALERTA;
  - Peirce somado 0,000, contra 0,169 do alerta único e 0,292 da regra "chuva forte no dia".
- **Fase 15 (balde com C_ef por ponto):** não passou no portão em Ibura nem em Mascarenhas (ADR 0038).
- **A regra só de chuva** é a candidata principal de 2027 (ADR 0038). Ela não diz por que um lugar alaga e outro não.
- **Rótulo da Defesa Civil** (2021–2024, 2 km), medido em 05/12:
  - 224 ocorrências em 17 dias;
  - Jaboatão sem nenhuma;
  - Ibura e Mascarenhas dividem 21 ocorrências;
  - todo positivo tem chuva (≥ 19,7 mm em 6 h).

## Opções consideradas

### A — Um modelo estatístico só: gatilho de chuva comum, lugar pela ficha automática, saída onde houver (proposta)

- **A favor:**
  - aprende com os dados como o lugar muda o efeito da chuva, sem fixar número físico global;
  - um ponto novo usa só a parte comum e a ficha;
  - o lugar é aprendido com muitos lugares da cidade (etapa 3), não com 5.
- **Contra:**
  - 17 dias de rótulo limitam a no máximo ~3 coeficientes;
  - o intercepto por ponto mistura densidade de registro com física;
  - o teste de deixar um ponto de fora tem rótulo compartilhado entre Ibura e Mascarenhas e nenhum positivo em Jaboatão
    (desenho, seção 5).

### B — Ficar só com a regra de chuva (ADR 0038) e o balde como explicação

- **A favor:** já está pré-registrada e é simples.
- **Contra:** não diferencia lugares. Um ponto novo herda a mesma regra sem saber se ali alaga.

### C — Repetir o balde com parâmetro global, mudando a geometria

- **Contra:** é o caminho do ADR 0036 e da Fase 15, que falhou duas vezes no portão de plausibilidade.

## Decisão

Proposta: seguir a opção A nas etapas 1 a 5 do prompt da onda 19, com as mudanças da seção 5 do desenho. O que for ao ar fica em
**sombra**, como terceiro candidato da validação de 2027, ao lado da R60 e do alerta único. A decisão final sai do teste de
deixar um ponto de fora (etapa 5), pelo critério escrito antes.

## Consequências

- **Fica melhor:** um ponto novo entra por receita. O efeito do lugar passa a ter número e intervalo.
- **Fica pior:** mais uma peça na sombra e no relatório semanal. O modelo depende do MDT (área do mosaico) e do ESIG (só
  Recife).
- **Precisa mudar:**
  - `tools/terreno` ganha `ficha` para lista qualquer;
  - extrato das bocas de lobo da cidade inteira;
  - etapa 3 com lista de lugares e sorteio OSM;
  - rota de sombra e migração só se a etapa 5 passar.
- **Como medir:** Peirce, POD, FAR, CSI, falsos por ponto-mês e PR-AUC no ponto de fora, contra a regra de 6 h, a R60, o alerta
  único e "nunca alerta" (etapa 5).

## Condições que reabririam a decisão

- A etapa 3 achar menos de ~60 lugares positivos geocodificáveis dentro do MDT: a suscetibilidade vira só descritiva.
- O teste de deixar um de fora não passar: o modelo não vai à sombra, e o resultado entra como negativo.
- Chegar rótulo com hora (pedidos 05 e 13) ou o registro das bombas (pedido 12).

## Resultado (05/12/2026)

- **Etapa 1, ficha do lugar** (`docs/sistema/FICHA-DO-LUGAR.md`):
  - 13 descritores para qualquer coordenada;
  - duas emendas depois do piloto Ibura (exutório fora do canal; trava da área), valendo para todos;
  - os 5 pontos batem com o que se sabia, com Ibura e Derby travados como na Fase 3.
- **Etapa 2, gatilho:** `mapi_ai/replicavel/gatilho.py`.
  - A validação do raio do `rain` (`PRE-REGISTRO-RAIO-RAIN.md`) mostrou que a versão "previsão" deve usar o `rain_v3`.
- **Etapa 3:** 28 lugares citados pela CTTU contra 376 pontos sorteados; descritiva, pela regra.
  - **O HAND separa melhor:** AUC 0,775 [0,707; 0,835].
  - Suscetibilidade: Ibura 0,89, Mascarenhas 0,90, Derby 0,85, CIn 0,28, Jaboatão 0,22
    (`projeto-mapi-ai/reports/suscetibilidade/`).
- **Etapas 4 e 5, deixar um ponto de fora** (`projeto-mapi-ai/reports/replicavel/`):
  - **Ibura:** Peirce +0,021 sobre a regra de 6 h, com metade dos falsos;
  - **Mascarenhas:** empate;
  - **Derby:** −0,005;
  - **CIn:** nunca alerta (HAND alto, −0,941);
  - **Jaboatão:** dentro do teto de falsos.
  - **Não passou.**
- **Etapa 6 não feita:** sem sombra, sem migração e sem tela, pela regra.
- **Consequência:**
  - continuam a regra de 6 h, a R60 e o alerta único como candidatos de 2027;
  - a receita funciona no tipo de lugar que a lista conhece (planície baixa perto de canal);
  - um ponto novo de outro tipo não pode receber o modelo sem conferência.
