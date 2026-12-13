# Balde genérico: previsão só com dados que existem para qualquer ponto (desenho)

- Status: aprovado pelo Lucas em 30/11 ("aprovado, pode seguir com o plano começando por Ibura"). Resultado das etapas 1 e 2: não adotado
  (ADR 0036; `projeto-mapi-ai/reports/generico/RELATORIO.md`)
- Data: 2026-11-30
- Tarefa: O16-F14
- Pedido do Lucas (30/11): "devemos focar nessa previsão para dados genéricos para todos os pontos, focando em um
  inicialmente, que escolhi o Ibura, e a partir dele conseguir validar outros cenários". Escolheu o caminho 1 (balde com
  dados comuns), começando por Ibura.

## 1. Intenção

Hoje cada ponto usa uma mistura própria de dados: cano do cadastro, bomba da literatura, comporta, revisão manual do
terreno. O resultado depende mais do que existe para cada ponto do que da chuva. Na reconstrução de 5,17 anos
(`projeto-mapi-ai/reports/fase13/RELATORIO.md`, segunda rodada), os dias com ALERTA por ano ficam assim:

| Ponto | Dias com ALERTA por ano | Observação |
|---|---|---|
| Mascarenhas | 21,7 | |
| Derby | 9,7 | |
| Ibura | 0 | ATENÇÃO em 194 dias por ano |
| CIn | 0 | |
| Jaboatão | — | sem dado |

Levar esse modelo a um sexto ponto exige levantar tudo de novo.

O Lucas quer um modelo cujos parâmetros saiam de regras únicas, aplicadas igual em qualquer coordenada. Ele seria
desenvolvido em Ibura e depois testado, sem ajuste, nos outros pontos e nos locais com relato. Se funcionar, a previsão
passa a valer para qualquer rua coberta pelo terreno, não só para os 5 pontos.

## 2. Metas, não metas, antimetas

- **Metas:**
  - Parâmetros calculados só por regras únicas.
  - Um ou dois valores globais, ajustados em Ibura.
  - Teste sem ajuste nos outros 4 pontos e, numa etapa seguinte, nos locais com relato.
  - Comparação, no mesmo teste, com o modelo de hoje e com uma regra que olha só a chuva.
- **Não metas:**
  - Bombas, comportas, cano do cadastro por ponto, revisão manual do terreno.
  - Hora do alagamento: os relatos só têm o dia.
  - Mudar o que vai ao ar nesta fase. Tudo roda fora do ar até passar no critério da seção 6.4.
- **Antimetas:**
  - Ajustar parâmetro por ponto: isso reconstrói o modelo de hoje.
  - Alerta que liga em toda chuva, como a ATENÇÃO de Ibura em 194 dias por ano.
  - Usar dados da validação de 2027.

## 3. Restrições

- **Núcleo só com dados de toda a região metropolitana:**
  - chuva: estações do Cemaden (PED, 2012–2026, depois da carga em andamento) e a previsão do `rain_v1`;
  - maré: tábua da DHN, com cota_MDT = maré_NR − 0,821 m (ADR 0009, emenda 1);
  - terreno: MDT do PE3D, 1 m, voo de 2016.
- **Camadas que só existem no Recife** (canais e bocas de lobo do ESIG, limpeza pela Central 156) entram depois, como
  acréscimos testados um de cada vez. Nunca entram no núcleo.
- **Rótulos:**
  - 225 ocorrências da Defesa Civil em 79 locais e 18 dias, de 13/05/2021 a 25/06/2024, todas só com o dia (consulta em
    `flood_occurrence`, 30/11);
  - esses dias já foram olhados (ADR 0031 e conferências da Fase 13). Por isso a avaliação aqui é de desenvolvimento, e a
    validação limpa é a de 2027, congelada até 15/03/2027.
- **Física e explicável**, como o Lucas pediu na Fase 13.
- **Escolhas fixadas antes de rodar**, num pré-registro, como nas Fases 4 e 13.

## 4. Caminhos considerados

1. **Balde com dados comuns (escolhido).** O mesmo balde de hoje, com parâmetros por regra única. Continua físico,
   explicável e transferível. Perde o que é específico do ponto, e por isso Ibura deve errar para mais.
2. **Índice de suscetibilidade com limiar de chuva.** Usa mais rótulos e é simples. Contra: é estatístico, e os 18 dias já
   foram olhados no ADR 0031.
3. **Manter o modelo por ponto e preencher as lacunas com valores comuns.** É o menor esforço. Contra: os pontos continuam
   inconsistentes entre si.

## 5. O modelo

Decidido pelo Lucas: caminho 1, começando por Ibura. O resto desta seção é proposta minha, aprovada junto com o documento.

1. **Entrada:** `C·P·A`, com C = 0,86 (o de hoje).
   - A é a área que chega ao ponto por qualquer rua: a regra (c) da Fase 13, D8 no MDT, já calculada em
     `docs/terreno/captacao/captacao.json` (Ibura 10.879 m²).
   - No núcleo, as bocas de lobo a montante não são descontadas.
   - Se não houver pixel de rua a 20 m do ponto (caso de Jaboatão na Fase 13), usa a área D8 de hoje (`point_terrain`),
     que também sai só do MDT, e registra o motivo.
   - A chuva é a do ponto (`chuva-ponto-v4`) e a prevista (`rain_v1`).
2. **Armazenamento:** curva cota-volume da depressão no MDT, a de hoje (`point_terrain_curve`).
3. **Capacidade da rede:** `Q = C·i_eq·A / 3,6·10⁶` (m³/s).
   - `i_eq` (mm/h) é o **único parâmetro global** e vale para a cidade inteira. Leitura: "a rede dá conta de i_eq mm/h de
     chuva sobre a área que chega ao ponto".
   - ALERTA usa `i_eq`. ATENÇÃO usa `0,6·i_eq`: o assoreamento de 20 cm num tubo de 0,6 m (Silva et al., 2020), o mesmo
     fator da regra C.
   - Referências: a curva de chuva do Recife (Silva e Araújo, 2013, Eq. 16) dá 92 mm/h (TR 1 ano) a 143 mm/h (TR 10 anos)
     em 10 min. O cadastro de Ibura equivale a 32–129 mm/h sobre 10.879 m².
4. **Saída afogada:** o fator de carga da regra B, `f = sqrt(clamp((rua − max(fora, soleira)) / (rua − soleira), 0, 1))`.
   - A **soleira genérica** é a cota da drenagem mais próxima no MDT: seguindo o D8 a jusante do ponto até a primeira célula
     com área acumulada ≥ `A_rede`. É a referência do HAND (Rennó et al., 2008; Nobre et al., 2011).
   - "fora" é a maré no MDT quando essa drenagem fica abaixo da preamar máxima de 2026 (2,59 m NR, ou seja, 1,77 m no MDT).
     Acima disso, a maré não entra.
   - A rua é a cota no raio de 3 m (emenda 3 da Fase 13).
   - Proposta: `A_rede` = 0,5 km², conferido contra os eixos de canal do ESIG no Recife antes de rodar.
   - Se o caminho a jusante não alcançar `A_rede` em 2 km, o ponto fica sem fator de maré, com o motivo `SEM_DRENAGEM`.
5. **Sem bomba e sem comporta**, o que é declarado na tela e no relatório.
6. **Nível:** o mesmo de hoje. ALERTA quando a lâmina chega a 15 cm no cenário q50; ATENÇÃO quando chega a 15 cm no q95 com
   `0,6·i_eq`.
7. **Acréscimos do Recife** (etapa 4, um de cada vez, cada um precisa melhorar o critério da seção 6):
   - (a) canal ao lado como segundo balde, sem bomba;
   - (b) bocas de lobo a montante;
   - (c) mistura da 156.

## 6. Ajuste em Ibura e teste nos outros

1. **Etapa 1, ajuste em Ibura.** Grade fixada antes: i_eq ∈ {20, 30, 40, 50, 60, 80, 100, 130} mm/h.
   - Nos dias do catálogo do ADR 0034 (`projeto-mapi-ai/reports/fase13/catalogo_adr0034_2026-11-29.json`; Ibura tem 13 dias
     com relato a 2 km e 74 sem relato), conto ALERTA no dia quando há ALERTA em algum passo de 10 min, no dia de Recife.
   - Escolho o i_eq que maximiza o **índice de Peirce** por dia (POD − POFD) entre os que cumprem duas condições na
     reconstrução de 5,17 anos:
     - dias com ALERTA por ano ≤ dias com chuva forte (12,73 em Ibura);
     - dias com ALERTA ou ATENÇÃO por ano ≤ 2 × os dias com chuva forte (antimeta "liga em toda chuva").
   - Empate: o maior i_eq, que dá menos alertas.
   - Dias sem dado ficam fora do numerador e do denominador.
   - Se nenhum valor da grade cumprir as duas condições, a etapa para e o resultado volta ao Lucas antes de qualquer
     transferência.
2. **Etapa 2, transferência sem ajuste.** O mesmo i_eq nos outros 4 pontos.
   - Relato POD, POFD e Peirce por dia no catálogo, com IC 95% por bootstrap de dias, e os dias por ano na reconstrução.
   - Comparo, nos mesmos dias, com:
     - (a) o modelo de hoje no ponto;
     - (b) a regra só de chuva: ALERTA se houve chuva FORTE (60 min ≥ 25,15 mm) no ponto no dia.
3. **Etapa 3, locais com relato** (plano à parte, depois das etapas 1 e 2). Rodo o núcleo:
   - nos 79 locais com relato;
   - em locais de controle sorteados em ruas do MDT a mais de 1 km de qualquer relato, com semente fixa;
   - nos 18 dias com relato e em dias com chuva sem relato.

   A medida é por local-dia.
4. **Critério para virar o modelo do ar**, fixado no pré-registro antes da etapa 2. As três condições valem juntas:
   - nos 5 pontos somados, o Peirce do genérico é ≥ o do modelo de hoje;
   - nos 5 pontos somados, o Peirce do genérico é maior que o da regra só de chuva;
   - os dias com ALERTA por ano ficam ≤ os dias com chuva forte em pelo menos 4 dos 5 pontos.

   Se passar, o genérico vai para o modo sombra ao lado do de hoje e entra no congelamento de 2027. Se não passar, fica
   como resultado da dissertação, e o modelo de hoje continua.

## 7. O que muda no código (orientação para quem constrói)

- **Terreno** (`tools/terreno`): uma etapa nova, `generico`, no container GDAL fixado.
  - Por ponto: cota da drenagem a jusante (D8 até `A_rede`), HAND, distância até a drenagem e motivo.
  - A área por qualquer rua já sai da etapa `captacao`.
  - A etapa recebe a lista de coordenadas, para servir depois aos locais da etapa 3.
  - Saída em `docs/terreno/generico/generico.json`, com SHA-256.
- **IA:** um módulo `mapi_ai/flood/generico.py` que monta os parâmetros do núcleo a partir desse JSON.
  - Reaproveita o `bucket10` e o motor de `criterio_fase13.py` (`estado`, `projeta`, `dias_forte_por_ano`,
    `dias_por_ano`).
  - Relatório em `reports/generico/` e testes no mesmo padrão da Fase 13.
- **API e front:** nada nesta fase.
- **Documentação:**
  - pré-registro `docs/estudos/balde-generico/PRE-REGISTRO-BALDE-GENERICO.md` antes da etapa 1;
  - emenda antes da etapa 2, com o i_eq escolhido;
  - ADR ao final;
  - linha no `PROGRESSO.md`.

## 8. Riscos declarados

- **Ibura** tem canal e bomba. O núcleo deve errar para mais ali, então o julgamento vem da etapa 2, não do encaixe em
  Ibura.
- **13 dias com relato por ponto** dão um Peirce com IC largo. O IC entra sempre no relatório.
- **Relato a 2 km** não prova alagamento no ponto. É o mesmo rótulo do catálogo do ADR 0034.
- **MDT de 2016:** obras e canais posteriores não aparecem.
- **A drenagem do MDT pode não coincidir com o canal real.** A conferência contra o ESIG no Recife mede isso antes de rodar.

## 9. O que fica para quem constrói

Nomes de funções e arquivos dentro do que a seção 7 diz, a organização dos testes e o formato interno do JSON.
