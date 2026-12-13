# 0036 — Balde genérico (só chuva, maré e MDT): não adotado

- Status: aprovado pelo critério pré-registrado (não passa; o modelo de hoje continua). Emenda 1 por decisão do Lucas (30/11)
- Data: 2026-11-30
- Decisores: Claude (autor), Lucas
- Tarefa: O16-F14

## Contexto

- Cada ponto usa hoje uma mistura própria de dados: cano do cadastro, bomba, comporta, revisão manual do terreno. Levar o
  modelo a um sexto ponto exige levantar tudo de novo.
- O Lucas pediu, em 30/11, um modelo só com dados que existem para qualquer ponto: desenvolvido em Ibura e testado, sem
  ajuste, nos outros. Desenho: `docs/estudos/balde-generico/2026-11-30-balde-generico-design.md`.
- O modelo: o mesmo balde de hoje, com a área por qualquer rua, a curva cota-volume de hoje e a capacidade
  `Q = C·i_eq·A / 3,6·10⁶` (ATENÇÃO com 0,6·i_eq). Na versão original, a saída afogada pela maré usava a soleira genérica
  (cota da drenagem a jusante no MDT).
- O único parâmetro, i_eq, foi ajustado em Ibura pelo Peirce por dia no catálogo do ADR 0034, sujeito a duas condições:
  - dias com ALERTA por ano ≤ dias com chuva FORTE por ano;
  - dias com ALERTA ou ATENÇÃO por ano ≤ 2 × dias com chuva FORTE por ano.
- Pré-registro: `docs/estudos/balde-generico/PRE-REGISTRO-BALDE-GENERICO.md`, commit `2753630`, antes de qualquer conta.

## Opções consideradas

### A — Balde com dados comuns (escolhido pelo Lucas, caminho 1)

- A favor: físico, explicável e transferível.
- Contra: perde o que é específico do ponto.
- Resultado na seção Decisão.

### B — Índice de suscetibilidade com limiar de chuva

- A favor: usa mais rótulos.
- Contra: é estatístico, e os 18 dias com relato já foram olhados no ADR 0031.
- Não foi construído.

### C — Manter o modelo por ponto e preencher as lacunas com valores comuns

- A favor: é o menor esforço.
- Contra: os pontos continuam inconsistentes entre si.
- Não foi construído.

## Decisão

**O balde genérico não vai ao ar, nem ao modo sombra.** O modelo de hoje (ADR 0035) continua.

1. **Drenagem a jusante** (`tools/terreno/generico.py`, `docs/terreno/generico/generico.json`).
   - A conferência contra os eixos de canal e rio do ESIG escolheu A_rede = 2,0 km². Com 0,5 km², só 2 dos 4 pontos do
     Recife caíram a até 50 m de um eixo.
   - Soleiras no MDT: Ibura 0,529 m, Derby 1,444 m, Mascarenhas 1,415 m, Jaboatão 37,23 m (acima da preamar). O CIn não
     chega à drenagem em 2 km.
2. **Etapa 1 com maré:** nenhum i_eq de 20 a 130 mm/h cumpriu as condições. Ibura ficou com 107,7 a 160,9 dias de ALERTA por
   ano, contra 12,73 de chuva FORTE.
   - Com a soleira genérica, a saída fica afogada (menos da metade da vazão) em 16,0% do tempo e fechada em 7,9%.
   - A depressão guarda 5,9 m³ até 15 cm acima da rua (`projeto-mapi-ai/reports/generico/RELATORIO.md`).
   - A etapa parou, e o resultado voltou ao Lucas.
3. **Emenda 1** (Lucas, "Tirar a maré do núcleo"; declarada como feita depois de ver a etapa 1): a maré sai do núcleo e vira
   acréscimo testado à parte.
   - A etapa 1 sem maré escolheu i_eq = 130 mm/h (emenda 2), o único que cumpre as condições. Com ele o núcleo não dá ALERTA
     em Ibura.
4. **Etapa 2 nos 5 pontos**, Peirce somado com IC 95% por bootstrap de dias:
   - genérico 0,000;
   - modelo de hoje 0,169 [0,021; 0,332];
   - regra só de chuva (FORTE no ponto no dia) 0,292 [0,026; 0,553];
   - diferença genérico − hoje [−0,332; −0,021]; genérico − só chuva [−0,553; −0,026].

   As condições 1 e 2 do critério falham.

## Consequências

- **Melhor:**
  - fica medido que, nos pontos estudados, só chuva e MDT não bastam. As depressões guardam pouco, e o balde vira um limiar
    de intensidade;
  - fica medido que a maré pela soleira genérica liga o alerta em mais de 100 dias por ano onde a saída real tem bomba;
  - a etapa de terreno `generico` serve a qualquer coordenada.
- **Pior:** a transferência a ruas sem levantamento continua sem modelo físico.
- **O que não muda:**
  - API, IA no ar e front;
  - a etapa 3 (locais com relato) não roda com este núcleo, que não dá ALERTA em ponto nenhum.
- **Achado que pede decisão própria:** a regra só de chuva teve o maior Peirce somado nestes dias, mas os IC se sobrepõem.
  Ela era só comparação. Para ser candidata, precisa de pré-registro próprio e da validação de 2027 (congelada até
  15/03/2027).

## Condições que reabririam a decisão

- Curva cota-volume dos pontos refeita até acima da rua, com regra única. A do Derby para 2,0 m acima do fundo, abaixo da
  rua.
- Um dado de ligação com o mar (bomba, comporta) que exista para a região inteira.
- Mais dias com relato com hora (a ATENÇÃO e o i_eq dependem do passo de 10 min, e o rótulo só tem o dia).
- A validação de 2027 mostrar o modelo de hoje abaixo da regra só de chuva.

## Emenda 2 (05/12/2026) — onda 19

O caminho que o ADR 0039 tentou depois deste (aprender, a partir dos dados, como o lugar muda o efeito da chuva, sem parâmetro
físico global) também não passou no seu critério: 2 de 4 pontos. O balde continua como explicação na tela.
