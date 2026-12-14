# Inventário da documentação do MAPi (api e ia)

- Data: 2026-12-13 · Base: `main` da api em `3ca1da9` e da ia em `e1b376d` (depois dos PRs #108–#114 e #42–#44).
- Pedido do Lucas: "Organizar a documentação do MAPi (api e ia)", etapa 1. Este arquivo é o retrato **antes** da mudança.
- Escopo: todo `.md` versionado da api e da ia, menos as skills (`.claude/skills/`, `.agents/`).

## Como os números foram tirados

- Tamanho: `os.path.getsize`. Última alteração: `git log -1 --format=%cs -- <arquivo>`.
- "Quem aponta": links Markdown `[..](..)` e caminhos completos (`docs/X.md`, `projeto-mapi-api/docs/X.md`) citados em
  qualquer `.md` dos dois repositórios. Código e JSON não entram nessa contagem; veja "O que não pode sair do lugar".
- Links quebrados antes da mudança: 1, fora do escopo (`.agents/skills/megacave/README.md` aponta para `docs/HONEST-NUMBERS.md`,
  que não existe).

## Resumo

| Classe | O que é | api | ia |
|---|---|---:|---:|
| VIVO | descreve o sistema hoje | 23 | 2 |
| DECISÃO | ADR | 50 | 0 |
| ESTUDO | pré-registro, resultado ou relatório de uma avaliação | 46 | 26 |
| PEDIDO | ofício, LAI ou pendência externa | 15 | 0 |
| EXTRATO | trecho de fonte ou relatório de dado (`docs/extratos/`) | 27 | 0 |
| HISTÓRICO | plano, estado ou relatório de onda antiga | 27 | 5 |
| APAGAR | proposta de apagar | 1 | 0 |
| **Total** | | **189** | **33** |

A classe EXTRATO não estava na lista do pedido. Os extratos são prova de fonte (o que cada órgão entrega, com data de
acesso), e parte deles é lida por código. Por isso ficam onde estão, em `docs/extratos/`.

## O que não pode sair do lugar (o código lê o caminho)

| Arquivo | Quem lê | Por isso |
|---|---|---|
| `docs/PRE-REGISTRO-REGRA-SO-CHUVA-2027.md` | `projeto-mapi-ai/scripts/modelo_card.py:158` (e o teste `tests/test_modelo_card.py` no CI da ia) | fica na raiz de `docs/` |
| `docs/extratos/reprise-eventos.md` | `projeto-mapi-ai/mapi_ai/reprise/extrato.py:14` | `extratos/` fica como está |
| `docs/extratos/esig-drenagem/geojson/` | `scripts/capacidade-galeria/amostra_mdt.py:24` | `extratos/` fica como está |
| `docs/PRE-REGISTRO-RAIN-V2.md` | a onda 20 ainda escreve nele | fica na raiz até a onda 20 fechar |
| `reports/<estudo>/` da ia | os scripts gravam e leem `reports/<nome>/` | nenhum relatório da ia muda de pasta |

Fora isso, cerca de 100 arquivos de código e JSON em cada repositório citam caminhos de `docs/` em comentário, docstring
ou campo `pre_registro` (contagem: `git grep -lE "(docs|reports)/[A-Za-z0-9_./-]+\.md" -- ":!*.md" | wc -l`: api 101,
ia 99). Isso não quebra nada ao rodar, mas o caminho citado fica velho. Os nomes dos arquivos não mudam, só a pasta;
a tabela de-para fica em `docs/arquivo/DE-PARA.md`.

## ADRs substituídos

- 0022 (chuva do ponto pelo maior valor) → substituído por **0037** no método padrão (`MAIS_PROXIMA` desde 30/11).
- 0026 (alerta por ponto) → o nível foi substituído por **0030** (alerta único); o 0026 já dizia isso no Status.
- 0007 (contrato de predição) descreve `POST /v1/predict/flood`, que saiu do serviço em 21/11 sem ADR que o substitua.
  Fica como está e entra como pendência: falta um ADR que registre a saída.

## Estudos encontrados

| Estudo | Arquivos |
|---|---|
| alerta-20min | `ia: reports/rain_v1b/SIMULACAO.md` |
| alerta-regressao | `ia: reports/RELATORIO-REGRESSAO.md`<br>`ia: reports/baseline_regressao.md` |
| avaliacao-f1 | `docs/INTERPRETACAO-F1.md`<br>`docs/MEMO-ESCASSEZ-DE-ROTULO.md`<br>`docs/MODELAGEM-IA.md`<br>`docs/PRE-REGISTRO-ANALISE-2.md`<br>`docs/PRE-REGISTRO-AVALIACAO.md`<br>`docs/RESULTADOS-AVALIACAO-F1.md`<br>`ia: avaliacao/README.md` |
| balde-generico | `docs/GLOSSARIO-BALDE-GENERICO.md`<br>`docs/PRE-REGISTRO-BALDE-GENERICO.md`<br>`docs/superpowers/plans/2026-11-30-balde-generico.md`<br>`docs/superpowers/specs/2026-11-30-balde-generico-design.md`<br>`ia: reports/generico/RELATORIO.md` |
| capacidade-galeria | `docs/PRE-REGISTRO-CALIBRACAO-INVERSA.md`<br>`docs/PRE-REGISTRO-CAPACIDADE-EFETIVA.md`<br>`docs/PRE-REGISTRO-CAPACIDADE-GALERIA.md`<br>`docs/PROPOSTA-REGRA-AREA-CONTRIBUICAO.md`<br>`ia: reports/calibracao/RELATORIO.md` |
| conferencia-semanal-rain | `docs/PRE-REGISTRO-CONFERENCIA-SEMANAL-RAIN.md` |
| cqr-rain-v1 | `docs/PRE-REGISTRO-CQR-RAIN-V1.md`<br>`ia: reports/cqr/RELATORIO.md` |
| descoberta-previsao-chuva | `ia: analysis/fase2/README.md` |
| dia-de-risco | `docs/RELATORIO-HORIZONTES.md`<br>`ia: reports/day_risk/RELATORIO.md` |
| entupimento-156 | `docs/MODELO-DISPONIBILIDADE-GALERIA.md`<br>`docs/PARAMETROS-ENTUPIMENTO.md`<br>`docs/PRE-REGISTRO-ENTUPIMENTO-156.md` |
| fatores-mare-limpeza | `ia: reports/fatores/RELATORIO.md` |
| fisica-canais | `docs/CANAIS-LEVANTAMENTO.md`<br>`docs/PRE-REGISTRO-FISICA-CANAIS.md`<br>`docs/superpowers/plans/2026-11-29-fisica-ibura-cin-canais.md`<br>`docs/superpowers/specs/2026-11-29-fisica-ibura-cin-design.md`<br>`ia: reports/fase13/RELATORIO.md` |
| fuso-chuva | `docs/PRE-REGISTRO-FUSO-CHUVA-ANA.md`<br>`docs/PRE-REGISTRO-FUSO-CHUVA.md`<br>`docs/RESULTADO-FUSO-CHUVA.md` |
| ibura-v0 | `docs/CATALOGO-EVENTOS-IBURA.md`<br>`docs/PRE-REGISTRO-IBURA-V0.md`<br>`ia: reports/ibura_v0/RELATORIO.md` |
| indice-caixa-branca | `docs/PRE-REGISTRO-INDICE-CAIXA-BRANCA.md`<br>`ia: reports/indice/RELATORIO.md` |
| modelo-replicavel | `docs/PRE-REGISTRO-MODELO-REPLICAVEL.md`<br>`docs/superpowers/specs/2026-12-05-modelo-replicavel-design.md`<br>`ia: reports/replicavel/RELATORIO.md` |
| perfil-chuva | `docs/PRE-REGISTRO-PERFIL-CHUVA.md`<br>`ia: reports/perfil_chuva/RELATORIO.md` |
| qc-pluviometros | `docs/RELATORIO-QC-PLUVIOMETROS.md` |
| radar-r1 | `docs/PRE-REGISTRO-RADAR-R1-UTILIDADE.md`<br>`docs/RESULTADO-RADAR-R1-UTILIDADE.md`<br>`ia: reports/radar/CONFERENCIA.md`<br>`ia: reports/radar/DIAGNOSTICO.md` |
| rain-v1 | `ia: reports/v4/rain/RELATORIO.md` |
| rain-v2 | `docs/PRE-REGISTRO-RAIN-V2.md`<br>`ia: reports/rain_v2/RELATORIO-FASE6.md` |
| rain-v3 | `ia: reports/rain_v3/RELATORIO.md` |
| raio-rain | `docs/PRE-REGISTRO-RAIO-RAIN.md`<br>`ia: reports/rain_raio/RELATORIO.md` |
| reconstrucao-5-anos | `ia: reports/reconstrucao/RELATORIO.md` |
| rotulo-estratificado | `ia: avaliacao/opcao_b/README.md` |
| satelite-rain-v2 | `docs/ONDA16-FASE6-SATELITE-RADAR.md`<br>`docs/PRE-REGISTRO-RAIN-V2-SATELITE.md`<br>`ia: reports/v4/rain_v2/RELATORIO.md` |
| suscetibilidade | `docs/PRE-REGISTRO-SUSCETIBILIDADE.md`<br>`ia: reports/suscetibilidade/RELATORIO.md` |
| validacao-2027 | `docs/CONGELAMENTO-2027.md`<br>`docs/PRE-REGISTRO-REGRA-SO-CHUVA-2027.md`<br>`docs/PRE-REGISTRO-VALIDACAO-2027.md`<br>`docs/superpowers/plans/2026-11-30-fase15-etapa-chuva.md`<br>`docs/superpowers/specs/2026-11-30-fase15-ficha-e-balde-unico-design.md`<br>`ia: reports/fase15/checagem_ibura.md`<br>`ia: reports/fase15/checagem_mascarenhas.md` |

## Tabela — projeto-mapi-api

Destino: caminho novo a partir de `docs/` (api) ou da raiz (ia); "fica" = não muda de lugar.

| Caminho | KB | Última alteração | Assunto | Descreve o sistema hoje? | Substituído por | Quem aponta | Classe | Destino |
|---|---:|---|---|---|---|---|---|---|
| `.claude/CONTEXT.md` | 5,2 | 2026-12-12 | Contexto para agentes de IA (fora da frente) | sim | — | 1: PROGRESSO.md | VIVO | fica |
| `.claude/mapi/PROGRESSO.md` | 218,1 | 2026-12-12 | Diário de todas as ondas; ganha índice no topo | sim | — | 19: ia:PROGRESSO.md, CONTEXT.md, CONTRIBUTING.md … | VIVO | fica |
| `CONTRIBUTING.md` | 3,4 | 2026-10-21 | Como contribuir (branch, PR, ADR) | sim | — | 2: PROGRESSO.md, CHECKLIST-RELEASE.md | VIVO | fica |
| `GEMINI.md` | 3,0 | 2026-10-21 | Instruções para agentes de IA (lido pelas skills) | sim | — | 8: CONTEXT.md, PROGRESSO.md, SKILL.md … | VIVO | fica |
| `README.md` | 15,1 | 2026-10-21 | README do repositório (como subir a API); tem emoji e partes antigas, não mexido | sim | — | 2: SKILL.md, REVISAO-INGESTAO-2026-11.md | VIVO | fica |
| `agents.md` | 7,7 | 2026-10-21 | Manual para agentes de IA (lido pelas skills) | sim | — | 12: CONTEXT.md, PROGRESSO.md, SKILL.md … | VIVO | fica |
| `docs/ALINHAMENTO-PONTOS.md` | 4,2 | 2026-11-21 | De onde vêm as coordenadas atuais dos pontos | sim | — | 6: GLOSSARIO-BALDE-GENERICO.md, ONDA16-ESTADO-INICIAL.md, ONDA16-FASE3-PONTOS.md … | VIVO | sistema/ALINHAMENTO-PONTOS.md |
| `docs/API.md` | 33,4 | 2026-12-05 | Rotas da API | sim | — | 6: PROGRESSO.md, CONTRIBUTING.md, CHECKLIST-RELEASE.md … | VIVO | sistema/API.md |
| `docs/CHECKLIST-RELEASE.md` | 8,7 | 2026-11-15 | Checklist antes de uma entrega (estado de 11/10 desatualizado) | sim | — | 5: PROGRESSO.md, CONTRIBUTING.md, PRONTIDAO-ACADEMICA.md … | VIVO | sistema/CHECKLIST-RELEASE.md |
| `docs/COMO-UM-PONTO-NOVO-ENTRA.md` | 1,5 | 2026-12-05 | Passo a passo de um ponto novo | sim | — | 1: PROGRESSO.md | VIVO | sistema/COMO-UM-PONTO-NOVO-ENTRA.md |
| `docs/EVENTOS-DE-CHUVA.md` | 20,1 | 2026-11-15 | Definição e tabela de eventos de chuva (ADR 0017) | sim | — | 10: PROGRESSO.md, API.md, GLOSSARIO.md … | VIVO | sistema/EVENTOS-DE-CHUVA.md |
| `docs/FICHA-DO-LUGAR.md` | 8,5 | 2026-12-05 | Receita da ficha automática de qualquer coordenada | sim | — | 4: PROGRESSO.md, COMO-UM-PONTO-NOVO-ENTRA.md, PARAMETROS-MODELO-FISICO.md … | VIVO | sistema/FICHA-DO-LUGAR.md |
| `docs/FONTES-E-LICENCAS.md` | 33,0 | 2026-12-05 | Fonte, licença e citação de cada dado | sim | — | 7: PROGRESSO.md, CONTRIBUTING.md, INGESTAO.md … | VIVO | sistema/FONTES-E-LICENCAS.md |
| `docs/GLOSSARIO.md` | 12,4 | 2026-12-05 | Termos do projeto | sim | — | 13: CONTEXT.md, PROGRESSO.md, SKILL.md … | VIVO | sistema/GLOSSARIO.md |
| `docs/INGESTAO.md` | 30,0 | 2026-11-30 | Pipeline de coleta e ingestão | sim | — | 16: ia:README.md, PROGRESSO.md, CONTRIBUTING.md … | VIVO | sistema/INGESTAO.md |
| `docs/MODELO-DE-DADOS.md` | 7,2 | 2026-11-16 | Tabelas e migrações | sim | — | 4: PROGRESSO.md, 0003-flyway-fonte-unica-do-schema.md, 0006-pipeline-de-ingestao.md … | VIVO | sistema/MODELO-DE-DADOS.md |
| `docs/OPERACAO-2027.md` | 6,2 | 2026-12-05 | Onde rodar a pilha até e durante 2027 (proposta) | sim | — | 1: 2026-12-05-modelo-replicavel-design.md | VIVO | sistema/OPERACAO-2027.md |
| `docs/PARAMETROS-MODELO-FISICO.md` | 21,9 | 2026-12-05 | Parâmetros do balde e limiar da regra de chuva | sim | — | 12: ia:RELATORIO-REGRESSAO.md, PROGRESSO.md, GLOSSARIO-BALDE-GENERICO.md … | VIVO | sistema/PARAMETROS-MODELO-FISICO.md |
| `docs/README.md` | 3,4 | 2026-11-15 | Índice da documentação; reescrito como "comece aqui" | sim | — | 1: PROGRESSO.md | VIVO | fica |
| `docs/SEGURANCA-LOCAL.md` | 2,0 | 2026-10-21 | O que só é seguro em ambiente local | sim | — | 3: PROGRESSO.md, CONTRIBUTING.md, CHECKLIST-RELEASE.md | VIVO | sistema/SEGURANCA-LOCAL.md |
| `docs/TERRENO-PE3D.md` | 27,5 | 2026-11-21 | Terreno LiDAR do PE3D e atributos por ponto | sim | — | 7: PROGRESSO.md, FICHA-DO-LUGAR.md, MEMO-ESCASSEZ-DE-ROTULO.md … | VIVO | sistema/TERRENO-PE3D.md |
| `docs/campo/FICHA-BOCAS-DE-LOBO.md` | 5,4 | 2026-12-05 | Ficha de campo das bocas de lobo | sim | — | 4: COMO-UM-PONTO-NOVO-ENTRA.md, FICHA-DO-LUGAR.md, MODELO-DISPONIBILIDADE-GALERIA.md … | VIVO | fica |
| `tools/terreno/README.md` | 5,4 | 2026-11-30 | Scripts do terreno PE3D | sim | — | 4: ONDA16-FASE3-PONTOS.md, PRONTIDAO-ACADEMICA.md, TERRENO-PE3D.md … | VIVO | fica |
| `docs/adr/0001-fuso-horario-utc-na-persistencia.md` | 2,7 | 2026-10-21 | Fuso horário: UTC na persistência, America/Recife só na exibição · Status: aprovado | sim | — | 0 | DECISÃO | fica |
| `docs/adr/0002-manter-arquitetura-em-camadas.md` | 1,7 | 2026-10-21 | Manter a arquitetura em camadas atual do backend · Status: aprovado | sim | — | 0 | DECISÃO | fica |
| `docs/adr/0003-flyway-fonte-unica-do-schema.md` | 1,4 | 2026-10-21 | Flyway como fonte única do schema · Status: aprovado | sim | — | 0 | DECISÃO | fica |
| `docs/adr/0004-testcontainers-nos-testes-de-integracao.md` | 1,3 | 2026-10-21 | Testcontainers (TimescaleDB) nos testes de integração · Status: aprovado | sim | — | 0 | DECISÃO | fica |
| `docs/adr/0005-escolha-do-banco.md` | 10,1 | 2026-10-21 | Escolha do banco: PostgreSQL 16 + TimescaleDB + PostGIS (e imagem fixa) · Status: **aprovado**  | sim | — | 1: MODELO-DE-DADOS.md | DECISÃO | fica |
| `docs/adr/0006-pipeline-de-ingestao.md` | 48,3 | 2026-11-16 | Pipeline de ingestão: staging bruto, validação e série consolidada em UTC · Status: **aprovado* | sim | — | 2: PROGRESSO.md, INGESTAO.md | DECISÃO | fica |
| `docs/adr/0007-contrato-de-predicao.md` | 16,5 | 2026-11-16 | Contrato de predição entre IA, backend e front · Status: **aprovado** (2026-10-10). Pontos 1–3  | sim | — | 0 | DECISÃO | fica |
| `docs/adr/0008-armazenamento-do-terreno.md` | 22,5 | 2026-10-21 | Armazenamento do terreno do PE3D · Status: **aprovado** (2026-10-10, Lucas, pergunta 24): migra | sim | — | 0 | DECISÃO | fica |
| `docs/adr/0009-referencia-vertical-mdt-mare.md` | 23,4 | 2026-11-22 | Referência vertical entre o MDT do PE3D e a tábua de maré · Status: **aprovado** (2026-10-10, L | sim | — | 2: auditoria-conversao-mare.md, referencia-vertical.md | DECISÃO | fica |
| `docs/adr/0010-perfil-operador-e-permissoes.md` | 5,0 | 2026-10-21 | Perfil OPERADOR e matriz de permissões · Status: **aprovado** (2026-10-21, Lucas, pergunta 32) | sim | — | 0 | DECISÃO | fica |
| `docs/adr/0011-alertas.md` | 5,4 | 2026-10-21 | Alertas: regras, avaliação e canais · Status: **aprovado** (2026-10-21, Lucas, pergunta 32) | sim | — | 0 | DECISÃO | fica |
| `docs/adr/0012-atualizacao-ao-vivo-por-sse.md` | 3,7 | 2026-10-21 | Atualização ao vivo por Server-Sent Events · Status: **aprovado** (2026-10-21, Lucas, pergunta  | sim | — | 0 | DECISÃO | fica |
| `docs/adr/0013-endpoint-publico-minha-rua.md` | 2,6 | 2026-10-21 | Endpoint público "Minha rua" · Status: **aprovado** (2026-10-21, Lucas, pergunta 32) | sim | — | 0 | DECISÃO | fica |
| `docs/adr/0014-simulacao-do-balde-na-ia.md` | 3,3 | 2026-10-21 | Simulação do balde (M1a) servida pela IA · Status: **aprovado** (2026-10-21, Lucas, pergunta 32 | sim | — | 0 | DECISÃO | fica |
| `docs/adr/0015-divergencias-convencoes-front.md` | 2,2 | 2026-10-21 | Divergências entre a skill do front e AGENTS.md/GEMINI.md · Status: **aprovado** (2026-10-21, L | sim | — | 0 | DECISÃO | fica |
| `docs/adr/0016-mapstruct-nos-mappers-novos.md` | 1,5 | 2026-10-21 | MapStruct nos mappers novos · Status: aprovado (2026-10-21, instrução do prompt da F2: "MapStru | sim | — | 0 | DECISÃO | fica |
| `docs/adr/0017-definicao-de-evento-de-chuva.md` | 6,2 | 2026-11-15 | Definição de evento de chuva para o modelo da galeria · Status: proposto (implementado; aguarda | em teste | — | 0 | DECISÃO | fica |
| `docs/adr/0018-vinculo-estacao-ponto-com-raio-maximo.md` | 3,0 | 2026-11-15 | Vínculo estação↔ponto com raio máximo e origem declarada · Status: aprovado (2026-11-08, Lucas) | sim | — | 0 | DECISÃO | fica |
| `docs/adr/0019-rotulo-multifonte-com-confianca.md` | 3,5 | 2026-11-15 | Rótulo de alagamento multifonte, com precisão e confiança declaradas · Status: aprovado (2026-1 | sim | — | 0 | DECISÃO | fica |
| `docs/adr/0020-recarga-do-banco-e-nome-mapi-db.md` | 3,3 | 2026-11-15 | Recarga do banco e troca de nome para mapi_db · Status: aprovado (2026-11-08, Lucas) | sim | — | 0 | DECISÃO | fica |
| `docs/adr/0021-cemaden-ped-fonte-historica.md` | 6,1 | 2026-11-16 | Cemaden PED como fonte histórica de chuva sub-horária · Status: aprovado (2026-11-09, Lucas: de | sim | — | 0 | DECISÃO | fica |
| `docs/adr/0022-chuva-do-ponto-maior-valor-entre-validas.md` | 6,5 | 2026-11-16 | Chuva do ponto: maior valor entre as estações válidas, com checagem espacial mensal · Status: a | sim | ADR 0037 | 0 | DECISÃO | fica |
| `docs/adr/0023-estacao-canonica-e-acumulado-medido.md` | 4,5 | 2026-11-15 | Estação canônica por coordenada e acumulado medido do Cemaden · Status: aprovado (autonomia da  | sim | — | 0 | DECISÃO | fica |
| `docs/adr/0024-avisos-oficiais-inmet.md` | 4,5 | 2026-11-16 | Avisos meteorológicos oficiais do INMET (exibição e arquivamento) · Status: proposto (implement | em teste | — | 0 | DECISÃO | fica |
| `docs/adr/0025-rotulo-hibrido-estratificado-e-proveniencia-chuva.md` | 4,3 | 2026-11-16 | Rótulo híbrido estratificado por precisão espacial e proveniência da chuva do ponto · Status: p | em teste | — | 0 | DECISÃO | fica |
| `docs/adr/0026-alerta-por-ponto-como-produto-principal.md` | 4,4 | 2026-11-28 | Alerta por ponto como produto principal · Status: proposto (implementado em modo sombra); **o n | em teste | ADR 0030 (o nível) | 0 | DECISÃO | fica |
| `docs/adr/0027-balde-a-10-min-e-posicao-fora-de-modelo-aprendido.md` | 6,0 | 2026-11-28 | Balde a 10 min em tempo real; posição e altitude fora de modelo aprendido · Status: proposto (i | em teste | — | 1: PROPOSTA-REGRA-AREA-CONTRIBUICAO.md | DECISÃO | fica |
| `docs/adr/0028-controle-de-qualidade-ao-vivo.md` | 2,1 | 2026-11-17 | Controle de qualidade ao vivo (emenda ao ADR 0022) · Status: proposto (implementado) | em teste | — | 0 | DECISÃO | fica |
| `docs/adr/0029-tela-por-horizonte.md` | 5,4 | 2026-11-22 | Tela por horizonte: INMET e MAPi lado a lado, sem combinar · Status: proposto (implementado na  | em teste | — | 0 | DECISÃO | fica |
| `docs/adr/0030-alerta-unico-por-ponto.md` | 9,9 | 2026-11-29 | Alerta único por ponto · Status: aprovado (Lucas, 22/11/2026: aval para completar todas as fa | sim | — | 0 | DECISÃO | fica |
| `docs/adr/0031-indice-caixa-branca-com-rotulo-real.md` | 3,1 | 2026-11-23 | Índice de risco caixa branca com rótulo real, só para comparação · Status: aprovado pelo Lucas  | sim | — | 0 | DECISÃO | fica |
| `docs/adr/0032-capacidade-efetiva-e-pico-da-chuva.md` | 4,8 | 2026-11-29 | Capacidade efetiva da galeria em faixa e pico de 10 min previsto · Status: aprovado (aval geral | sim | — | 0 | DECISÃO | fica |
| `docs/adr/0033-satelite-e-radar-para-antecedencia.md` | 4,7 | 2026-11-28 | Satélite (GOES RRQPE) e radar para ver a chuva chegando do mar · Status: aprovado (aval geral d | sim | — | 0 | DECISÃO | fica |
| `docs/adr/0034-reproducao-de-eventos-reais-no-mapa.md` | 4,3 | 2026-11-28 | Reprodução de eventos reais no mapa (simulação sem gravar) · Status: aprovado (pedido do Lucas  | sim | — | 0 | DECISÃO | fica |
| `docs/adr/0035-fisica-dos-canais-e-dos-pontos.md` | 5,4 | 2026-11-29 | Física dos canais e dos pontos no nível do alerta · Status: aprovado em modo sombra (Lucas, 29/ | sim | — | 1: 2026-11-29-fisica-ibura-cin-canais.md | DECISÃO | fica |
| `docs/adr/0036-balde-generico.md` | 5,0 | 2026-12-05 | Balde genérico (só chuva, maré e MDT): não adotado · Status: aprovado pelo critério pré-registr | sim | — | 2: PROGRESSO.md, 2026-11-30-balde-generico.md | DECISÃO | fica |
| `docs/adr/0037-metodo-da-chuva-do-ponto.md` | 7,0 | 2026-12-05 | Método da chuva do ponto: mais próxima válida e IDW ao lado do máximo · Status: **aprovado** pe | sim | — | 0 | DECISÃO | fica |
| `docs/adr/0038-regra-so-de-chuva-como-candidata.md` | 4,5 | 2026-12-05 | Regra só de chuva como candidata a alerta principal; balde como explicação · Status: aprovado p | sim | — | 0 | DECISÃO | fica |
| `docs/adr/0039-modelo-replicavel-gatilho-lugar-saida.md` | 5,2 | 2026-12-05 | Modelo replicável: gatilho × lugar × saída · Status: **rejeitado como alerta pelo critério pré- | não | — | 1: 2026-12-05-modelo-replicavel-design.md | DECISÃO | fica |
| `docs/adr/0040-gravar-ensembles-ao-vivo.md` | 3,8 | 2026-12-12 | Gravar os ensembles do Open-Meteo ao vivo, desde já · Status: proposto (implementado na branch  | sim | — | 0 | DECISÃO | fica |
| `docs/adr/0041-qc-dos-pluviometros-por-leitura.md` | 4,5 | 2026-12-12 | Controle de qualidade dos pluviômetros por leitura, com flags e fora do ar · Status: proposto | em teste | — | 0 | DECISÃO | fica |
| `docs/adr/0042-acumulado-travado.md` | 2,8 | 2026-12-12 | Regra de QC: acumulado travado · Status: proposto | em teste | — | 0 | DECISÃO | fica |
| `docs/adr/0043-intervalo-de-envio-longo.md` | 2,0 | 2026-12-12 | Regra de QC: intervalo de envio maior que 1 h · Status: proposto | em teste | — | 0 | DECISÃO | fica |
| `docs/adr/0044-leitura-duplicada.md` | 1,9 | 2026-12-12 | Regra de QC: leitura duplicada · Status: proposto | em teste | — | 0 | DECISÃO | fica |
| `docs/adr/0045-limite-fisico-10-e-60-min.md` | 2,7 | 2026-12-12 | Regra de QC: limite físico em 10 min e em 1 h · Status: proposto | em teste | — | 0 | DECISÃO | fica |
| `docs/adr/0046-vizinho-incoerente.md` | 1,9 | 2026-12-12 | Regra de QC: vizinho incoerente (hora seca entre vizinhas molhadas) · Status: proposto | em teste | — | 0 | DECISÃO | fica |
| `docs/adr/0047-entupimento.md` | 2,1 | 2026-12-12 | Regra de QC: entupimento tira a estação do alvo · Status: proposto | em teste | — | 0 | DECISÃO | fica |
| `docs/adr/0048-rodadas-avulsas-do-ifs-9km.md` | 6,3 | 2026-12-13 | Rodadas avulsas do ECMWF IFS 9 km (Single Runs API) desde março de 2024 · Status: proposto | em teste | — | 0 | DECISÃO | fica |
| `docs/adr/0049-rotulos-e-bases-do-rain-v2.md` | 3,8 | 2026-12-13 | Rótulos, bases e métricas do rain_v2 por janela · Status: proposto | em teste | — | 0 | DECISÃO | fica |
| `docs/adr/0050-radar-apac-pseudo-dbz-e-trava-do-0033.md` | 3,6 | 2026-12-13 | Radar da APAC: rever a trava do ADR 0033 e ler as classes como pseudo-dBZ · Status: proposto | em teste | — | 0 | DECISÃO | fica |
| `docs/CANAIS-LEVANTAMENTO.md` | 5,1 | 2026-11-29 | Levantamento dos canais | não (registro de estudo) | — | 7: PROGRESSO.md, PRE-REGISTRO-FISICA-CANAIS.md, 0035-fisica-dos-canais-e-dos-pontos.md … | ESTUDO · fisica-canais | estudos/fisica-canais/CANAIS-LEVANTAMENTO.md |
| `docs/CATALOGO-EVENTOS-IBURA.md` | 3,1 | 2026-12-05 | Catálogo de eventos datados de Ibura | não (registro de estudo) | — | 4: PROGRESSO.md, APRESENTACAO-0812.md, IBURA-PLANO-0812.md … | ESTUDO · ibura-v0 | estudos/ibura-v0/CATALOGO-EVENTOS-IBURA.md |
| `docs/CONGELAMENTO-2027.md` | 2,4 | 2026-11-28 | Como congelar o sistema para 2027 | não (registro de estudo) | — | 6: PROGRESSO.md, OPERACAO-2027.md, PRE-REGISTRO-REGRA-SO-CHUVA-2027.md … | ESTUDO · validacao-2027 | estudos/validacao-2027/CONGELAMENTO-2027.md |
| `docs/GLOSSARIO-BALDE-GENERICO.md` | 6,8 | 2026-11-30 | Termos do balde genérico | não (registro de estudo) | — | 2: PROGRESSO.md, 2026-11-30-fase15-etapa-chuva.md | ESTUDO · balde-generico | estudos/balde-generico/GLOSSARIO-BALDE-GENERICO.md |
| `docs/INTERPRETACAO-F1.md` | 30,1 | 2026-10-21 | Leitura do resultado da F1 e limitações | não (registro de estudo) | — | 6: ia:GUIA-DO-PROJETO-IA.md, PROGRESSO.md, PENDENCIAS-DE-INFORMACAO.md … | ESTUDO · avaliacao-f1 | estudos/avaliacao-f1/INTERPRETACAO-F1.md |
| `docs/MEMO-ESCASSEZ-DE-ROTULO.md` | 41,4 | 2026-10-21 | Memorando: pouco rótulo e desenho da dissertação | não (registro de estudo) | — | 7: ia:GUIA-DO-PROJETO-IA.md, CONTEXT.md, PROGRESSO.md … | ESTUDO · avaliacao-f1 | estudos/avaliacao-f1/MEMO-ESCASSEZ-DE-ROTULO.md |
| `docs/MODELAGEM-IA.md` | 84,2 | 2026-10-21 | Método da F1 (balde, verificação diária, papel do ML) | não (registro de estudo) | — | 11: ia:GUIA-DO-PROJETO-IA.md, CONTEXT.md, PROGRESSO.md … | ESTUDO · avaliacao-f1 | estudos/avaliacao-f1/MODELAGEM-IA.md |
| `docs/MODELO-DISPONIBILIDADE-GALERIA.md` | 7,4 | 2026-11-21 | Desenho falha e reparo da galeria | não (registro de estudo) | — | 1: 09-lai-emlurb-limpeza-preventiva.md | ESTUDO · entupimento-156 | estudos/entupimento-156/MODELO-DISPONIBILIDADE-GALERIA.md |
| `docs/ONDA16-FASE6-SATELITE-RADAR.md` | 4,0 | 2026-11-29 | Relatório da Fase 6 (chuva do mar) | não (registro de estudo) | — | 1: PROGRESSO.md | ESTUDO · satelite-rain-v2 | estudos/satelite-rain-v2/ONDA16-FASE6-SATELITE-RADAR.md |
| `docs/PARAMETROS-ENTUPIMENTO.md` | 8,6 | 2026-11-21 | Fatores de entupimento da literatura | não (registro de estudo) | — | 2: ia:RELATORIO.md, ONDA16-ESTADO-INICIAL.md | ESTUDO · entupimento-156 | estudos/entupimento-156/PARAMETROS-ENTUPIMENTO.md |
| `docs/PRE-REGISTRO-ANALISE-2.md` | 24,1 | 2026-10-21 | 2ª análise: balde com chuva da ANA | não (registro de estudo) | — | 3: PROGRESSO.md, RELATORIO-REVISAO.md, ai.md | ESTUDO · avaliacao-f1 | estudos/avaliacao-f1/PRE-REGISTRO-ANALISE-2.md |
| `docs/PRE-REGISTRO-AVALIACAO.md` | 25,5 | 2026-10-21 | Protocolo da avaliação F1 | não (registro de estudo) | — | 11: ia:README.md, PROGRESSO.md, CONTRIBUTING.md … | ESTUDO · avaliacao-f1 | estudos/avaliacao-f1/PRE-REGISTRO-AVALIACAO.md |
| `docs/PRE-REGISTRO-BALDE-GENERICO.md` | 10,1 | 2026-11-30 | Balde genérico (Fase 14) | não (registro de estudo) | — | 6: ia:RELATORIO.md, PROGRESSO.md, 0036-balde-generico.md … | ESTUDO · balde-generico | estudos/balde-generico/PRE-REGISTRO-BALDE-GENERICO.md |
| `docs/PRE-REGISTRO-CALIBRACAO-INVERSA.md` | 3,3 | 2026-11-23 | Calibração inversa (Fase 4.3) | não (registro de estudo) | — | 5: ia:RELATORIO.md, ONDA16-RELATORIO-FINAL.md, PRE-REGISTRO-CAPACIDADE-EFETIVA.md … | ESTUDO · capacidade-galeria | estudos/capacidade-galeria/PRE-REGISTRO-CALIBRACAO-INVERSA.md |
| `docs/PRE-REGISTRO-CAPACIDADE-EFETIVA.md` | 5,9 | 2026-11-23 | Capacidade efetiva em faixa (Fase 4.1) | não (registro de estudo) | — | 3: PARAMETROS-MODELO-FISICO.md, PRE-REGISTRO-CALIBRACAO-INVERSA.md, 0032-capacidade-efetiva-e-pico-da-chuva.md | ESTUDO · capacidade-galeria | estudos/capacidade-galeria/PRE-REGISTRO-CAPACIDADE-EFETIVA.md |
| `docs/PRE-REGISTRO-CAPACIDADE-GALERIA.md` | 7,2 | 2026-11-21 | Capacidade pelo cadastro ESIG | não (registro de estudo) | — | 3: PARAMETROS-MODELO-FISICO.md, PRE-REGISTRO-CAPACIDADE-EFETIVA.md, 0027-balde-a-10-min-e-posicao-fora-de-modelo-aprendido.md | ESTUDO · capacidade-galeria | estudos/capacidade-galeria/PRE-REGISTRO-CAPACIDADE-GALERIA.md |
| `docs/PRE-REGISTRO-CONFERENCIA-SEMANAL-RAIN.md` | 2,9 | 2026-11-22 | Regra da conferência semanal do rain_v1 | não (registro de estudo) | — | 2: INGESTAO.md, 0029-tela-por-horizonte.md | ESTUDO · conferencia-semanal-rain | estudos/conferencia-semanal-rain/PRE-REGISTRO-CONFERENCIA-SEMANAL-RAIN.md |
| `docs/PRE-REGISTRO-CQR-RAIN-V1.md` | 2,9 | 2026-11-28 | Intervalo conforme do rain_v1 | não (registro de estudo) | — | 3: ia:RELATORIO.md, FONTES-E-LICENCAS.md, PRE-REGISTRO-VALIDACAO-2027.md | ESTUDO · cqr-rain-v1 | estudos/cqr-rain-v1/PRE-REGISTRO-CQR-RAIN-V1.md |
| `docs/PRE-REGISTRO-ENTUPIMENTO-156.md` | 9,5 | 2026-11-22 | Entupimento e limpeza pela Central 156 | não (registro de estudo) | — | 4: ONDA16-RELATORIO-FINAL.md, PARAMETROS-MODELO-FISICO.md, 0030-alerta-unico-por-ponto.md … | ESTUDO · entupimento-156 | estudos/entupimento-156/PRE-REGISTRO-ENTUPIMENTO-156.md |
| `docs/PRE-REGISTRO-FISICA-CANAIS.md` | 11,7 | 2026-11-29 | Física dos canais, Ibura e CIn (Fase 13) | não (registro de estudo) | — | 5: ia:RELATORIO.md, PROGRESSO.md, 0035-fisica-dos-canais-e-dos-pontos.md … | ESTUDO · fisica-canais | estudos/fisica-canais/PRE-REGISTRO-FISICA-CANAIS.md |
| `docs/PRE-REGISTRO-FUSO-CHUVA-ANA.md` | 6,0 | 2026-12-12 | Teste de fuso da ANA refeito | não (registro de estudo) | — | 1: RESULTADO-FUSO-CHUVA.md | ESTUDO · fuso-chuva | estudos/fuso-chuva/PRE-REGISTRO-FUSO-CHUVA-ANA.md |
| `docs/PRE-REGISTRO-FUSO-CHUVA.md` | 9,8 | 2026-12-12 | Teste de fuso das fontes de chuva | não (registro de estudo) | — | 3: PROGRESSO.md, PRE-REGISTRO-FUSO-CHUVA-ANA.md, RESULTADO-FUSO-CHUVA.md | ESTUDO · fuso-chuva | estudos/fuso-chuva/PRE-REGISTRO-FUSO-CHUVA.md |
| `docs/PRE-REGISTRO-IBURA-V0.md` | 4,9 | 2026-12-05 | Índice chuva × maré prevista | não (registro de estudo) | — | 3: ia:RELATORIO.md, PROGRESSO.md, APRESENTACAO-0812.md | ESTUDO · ibura-v0 | estudos/ibura-v0/PRE-REGISTRO-IBURA-V0.md |
| `docs/PRE-REGISTRO-INDICE-CAIXA-BRANCA.md` | 2,8 | 2026-11-23 | Índice caixa branca (Fase 5) | não (registro de estudo) | — | 3: ia:RELATORIO.md, PROGRESSO.md, 0031-indice-caixa-branca-com-rotulo-real.md | ESTUDO · indice-caixa-branca | estudos/indice-caixa-branca/PRE-REGISTRO-INDICE-CAIXA-BRANCA.md |
| `docs/PRE-REGISTRO-MODELO-REPLICAVEL.md` | 3,9 | 2026-12-05 | Gatilho × lugar × saída | não (registro de estudo) | — | 2: ia:RELATORIO.md, PARAMETROS-MODELO-FISICO.md | ESTUDO · modelo-replicavel | estudos/modelo-replicavel/PRE-REGISTRO-MODELO-REPLICAVEL.md |
| `docs/PRE-REGISTRO-PERFIL-CHUVA.md` | 3,6 | 2026-11-23 | Pico de 10 min previsto (Fase 4.2) | não (registro de estudo) | — | 3: ia:RELATORIO.md, PARAMETROS-MODELO-FISICO.md, 0032-capacidade-efetiva-e-pico-da-chuva.md | ESTUDO · perfil-chuva | estudos/perfil-chuva/PRE-REGISTRO-PERFIL-CHUVA.md |
| `docs/PRE-REGISTRO-RADAR-R1-UTILIDADE.md` | 4,7 | 2026-12-13 | Radar da APAC ajuda a ver a chuva? | não (registro de estudo) | — | 2: RESULTADO-RADAR-R1-UTILIDADE.md, 0050-radar-apac-pseudo-dbz-e-trava-do-0033.md | ESTUDO · radar-r1 | estudos/radar-r1/PRE-REGISTRO-RADAR-R1-UTILIDADE.md |
| `docs/PRE-REGISTRO-RAIN-V2-SATELITE.md` | 5,2 | 2026-11-28 | Satélite sobre o mar (Fase 6.2) | não (registro de estudo) | — | 4: ia:RELATORIO.md, PROGRESSO.md, ONDA16-FASE6-SATELITE-RADAR.md … | ESTUDO · satelite-rain-v2 | estudos/satelite-rain-v2/PRE-REGISTRO-RAIN-V2-SATELITE.md |
| `docs/PRE-REGISTRO-RAIN-V2.md` | 5,4 | 2026-12-13 | rain_v2 0 a 4 h. FICA NO LUGAR enquanto a onda 20 estiver aberta | não (registro de estudo) | — | 0 | ESTUDO · rain-v2 | fica |
| `docs/PRE-REGISTRO-RAIO-RAIN.md` | 3,1 | 2026-12-05 | Raio da chuva do ponto no treino do rain_v1 | não (registro de estudo) | — | 2: ia:RELATORIO.md, 2026-12-05-modelo-replicavel-design.md | ESTUDO · raio-rain | estudos/raio-rain/PRE-REGISTRO-RAIO-RAIN.md |
| `docs/PRE-REGISTRO-REGRA-SO-CHUVA-2027.md` | 9,0 | 2026-11-30 | Regra só de chuva candidata a 2027. FICA NO LUGAR: projeto-mapi-ai/scripts/modelo_card.py:158 l | não (registro de estudo) | — | 4: PROGRESSO.md, PRE-REGISTRO-VALIDACAO-2027.md, 0038-regra-so-de-chuva-como-candidata.md … | ESTUDO · validacao-2027 | fica |
| `docs/PRE-REGISTRO-SUSCETIBILIDADE.md` | 3,8 | 2026-12-05 | Suscetibilidade com muitos lugares | não (registro de estudo) | — | 1: ia:RELATORIO.md | ESTUDO · suscetibilidade | estudos/suscetibilidade/PRE-REGISTRO-SUSCETIBILIDADE.md |
| `docs/PRE-REGISTRO-VALIDACAO-2027.md` | 6,9 | 2026-12-05 | Validação do alerta na quadra chuvosa de 2027 | não (registro de estudo) | — | 5: ia:RELATORIO-REGRESSAO.md, PROGRESSO.md, CONGELAMENTO-2027.md … | ESTUDO · validacao-2027 | estudos/validacao-2027/PRE-REGISTRO-VALIDACAO-2027.md |
| `docs/PROPOSTA-REGRA-AREA-CONTRIBUICAO.md` | 9,9 | 2026-11-21 | Regra da área de contribuição | não (registro de estudo) | — | 4: ONDA16-FASE3-PONTOS.md, TERRENO-PE3D.md, 0027-balde-a-10-min-e-posicao-fora-de-modelo-aprendido.md … | ESTUDO · capacidade-galeria | estudos/capacidade-galeria/PROPOSTA-REGRA-AREA-CONTRIBUICAO.md |
| `docs/RELATORIO-HORIZONTES.md` | 5,0 | 2026-11-22 | INMET por município e "dia de risco" | não (registro de estudo) | — | 1: PROGRESSO.md | ESTUDO · dia-de-risco | estudos/dia-de-risco/RELATORIO-HORIZONTES.md |
| `docs/RELATORIO-QC-PLUVIOMETROS.md` | 17,7 | 2026-12-12 | QC dos pluviômetros (ADRs 0041 a 0047) | não (registro de estudo) | — | 2: PROGRESSO.md, 0041-qc-dos-pluviometros-por-leitura.md | ESTUDO · qc-pluviometros | estudos/qc-pluviometros/RELATORIO-QC-PLUVIOMETROS.md |
| `docs/RESULTADO-FUSO-CHUVA.md` | 7,0 | 2026-12-12 | Resultado dos dois testes | não (registro de estudo) | — | 5: PROGRESSO.md, PRE-REGISTRO-FUSO-CHUVA-ANA.md, PRE-REGISTRO-FUSO-CHUVA.md … | ESTUDO · fuso-chuva | estudos/fuso-chuva/RESULTADO-FUSO-CHUVA.md |
| `docs/RESULTADO-RADAR-R1-UTILIDADE.md` | 2,3 | 2026-12-13 | Resultado do R1.5 | não (registro de estudo) | — | 1: PRE-REGISTRO-RADAR-R1-UTILIDADE.md | ESTUDO · radar-r1 | estudos/radar-r1/RESULTADO-RADAR-R1-UTILIDADE.md |
| `docs/RESULTADOS-AVALIACAO-F1.md` | 13,2 | 2026-10-21 | Resultado da F1 | não (registro de estudo) | — | 8: PROGRESSO.md, INTERPRETACAO-F1.md, PRE-REGISTRO-ANALISE-2.md … | ESTUDO · avaliacao-f1 | estudos/avaliacao-f1/RESULTADOS-AVALIACAO-F1.md |
| `docs/superpowers/plans/2026-11-29-fisica-ibura-cin-canais.md` | 15,8 | 2026-11-29 | Plano da Fase 13 | não (registro de estudo) | — | 1: PRE-REGISTRO-FISICA-CANAIS.md | ESTUDO · fisica-canais | estudos/fisica-canais/2026-11-29-fisica-ibura-cin-canais.md |
| `docs/superpowers/plans/2026-11-30-balde-generico.md` | 16,9 | 2026-11-30 | Plano | não (registro de estudo) | — | 2: PROGRESSO.md, PRE-REGISTRO-BALDE-GENERICO.md | ESTUDO · balde-generico | estudos/balde-generico/2026-11-30-balde-generico.md |
| `docs/superpowers/plans/2026-11-30-fase15-etapa-chuva.md` | 5,9 | 2026-11-30 | Plano da Fase 15 | não (registro de estudo) | — | 1: PROGRESSO.md | ESTUDO · validacao-2027 | estudos/validacao-2027/2026-11-30-fase15-etapa-chuva.md |
| `docs/superpowers/specs/2026-11-29-fisica-ibura-cin-design.md` | 9,6 | 2026-11-29 | Desenho da Fase 13 | não (registro de estudo) | — | 4: PROGRESSO.md, PRE-REGISTRO-FISICA-CANAIS.md, 0035-fisica-dos-canais-e-dos-pontos.md … | ESTUDO · fisica-canais | estudos/fisica-canais/2026-11-29-fisica-ibura-cin-design.md |
| `docs/superpowers/specs/2026-11-30-balde-generico-design.md` | 10,2 | 2026-11-30 | Desenho | não (registro de estudo) | — | 5: ia:RELATORIO.md, PROGRESSO.md, PRE-REGISTRO-BALDE-GENERICO.md … | ESTUDO · balde-generico | estudos/balde-generico/2026-11-30-balde-generico-design.md |
| `docs/superpowers/specs/2026-11-30-fase15-ficha-e-balde-unico-design.md` | 5,4 | 2026-11-30 | Desenho da Fase 15 | não (registro de estudo) | — | 2: PROGRESSO.md, 2026-11-30-fase15-etapa-chuva.md | ESTUDO · validacao-2027 | estudos/validacao-2027/2026-11-30-fase15-ficha-e-balde-unico-design.md |
| `docs/superpowers/specs/2026-12-05-modelo-replicavel-design.md` | 10,8 | 2026-12-05 | Desenho da onda 19 | não (registro de estudo) | — | 3: PROGRESSO.md, PRE-REGISTRO-MODELO-REPLICAVEL.md, 0039-modelo-replicavel-gatilho-lugar-saida.md | ESTUDO · modelo-replicavel | estudos/modelo-replicavel/2026-12-05-modelo-replicavel-design.md |
| `docs/PENDENCIAS-DE-INFORMACAO.md` | 29,7 | 2026-11-29 | O que depende de órgãos externos e qual pedido cobre | sim (pendência) | — | 6: ONDA16-RELATORIO-FINAL.md, RELATORIO-REVISAO.md, ROADMAP-REVISAO.md … | PEDIDO | pedidos/PENDENCIAS-DE-INFORMACAO.md |
| `docs/pedidos/01-chm-dhn-ficha-f41-recife.md` | 2,4 | 2026-11-22 | > Revisado em 2026-10-11: a F-41 foi obtida (docs/extratos/f41-porto-recife.md); o pedido ficou | sim (pendência) | — | 2: ONDA16-ESTADO-INICIAL.md, PENDENCIAS-DE-INFORMACAO.md | PEDIDO | fica |
| `docs/pedidos/02-ibge-rn-maregrafo-nmm-recife.md` | 2,0 | 2026-10-21 | > **Opcional desde 2026-10-11.** A F-41 liga o NR às RN 2603F e 393T do IBGE, e o BDG publica a | sim (pendência) | — | 1: PENDENCIAS-DE-INFORMACAO.md | PEDIDO | fica |
| `docs/pedidos/03-pe3d-relatorio-tecnico-mdt.md` | 2,5 | 2026-11-21 | > Opcional desde 2026-10-11 (ADR 0009, emenda 2): o refluxo de maré saiu do escopo; o pedido só | sim (pendência) | — | 1: PENDENCIAS-DE-INFORMACAO.md | PEDIDO | fica |
| `docs/pedidos/04-defesa-civil-tolerancia-falso-alarme.md` | 1,3 | 2026-10-21 | **Para:** Defesa Civil do Recife — [setor de monitoramento / gestão de risco] | sim (pendência) | — | 2: PROGRESSO.md, PENDENCIAS-DE-INFORMACAO.md | PEDIDO | fica |
| `docs/pedidos/05-lai-defesa-civil-registros-alagamento.md` | 3,3 | 2026-10-21 | **Canal oficial:** Portal da Transparência da Prefeitura do Recife, formulário "Pedido de Acess | sim (pendência) | — | 2: PENDENCIAS-DE-INFORMACAO.md, s2id-rmr.md | PEDIDO | fica |
| `docs/pedidos/06-lai-emlurb-cadastro-microdrenagem.md` | 7,0 | 2026-11-29 | **Canal oficial:** Portal da Transparência da Prefeitura do Recife, formulário "Pedido de Acess | sim (pendência) | — | 3: PROGRESSO.md, PENDENCIAS-DE-INFORMACAO.md, RELATORIO-PREENCHIMENTO.md | PEDIDO | fica |
| `docs/pedidos/07-lai-bombeiros-pe-atendimentos-alagamento.md` | 2,7 | 2026-11-15 | **Canal oficial:** Portal da Transparência de Pernambuco, Sistema de Informação ao Cidadão (e-S | sim (pendência) | — | 0 | PEDIDO | fica |
| `docs/pedidos/08-lai-jaboatao-cadastro-microdrenagem.md` | 3,6 | 2026-11-23 | **Canal oficial:** e-SIC da Ouvidoria Geral da Prefeitura do Jaboatão dos Guararapes (Lei munic | sim (pendência) | — | 1: PENDENCIAS-DE-INFORMACAO.md | PEDIDO | fica |
| `docs/pedidos/09-lai-emlurb-limpeza-preventiva.md` | 3,2 | 2026-11-21 | **Canal oficial:** Portal da Transparência da Prefeitura do Recife, formulário "Pedido de Acess | sim (pendência) | — | 0 | PEDIDO | fica |
| `docs/pedidos/10-apac-duas-unas-limiares-e-fuso.md` | 3,6 | 2026-12-05 | **Canal:** formulário de contato da APAC ou e-mail da Diretoria de Meteorologia e Mudanças Clim | sim (pendência) | — | 2: APRESENTACAO-0812.md, ONDA16-FASE7-COLETA.md | PEDIDO | fica |
| `docs/pedidos/11-lai-ufpe-drenagem-campus.md` | 3,4 | 2026-11-29 | **Canal oficial:** Fala.BR (plataforma federal de acesso à informação; a UFPE é autarquia feder | sim (pendência) | — | 1: drenagem-ufpe.md | PEDIDO | fica |
| `docs/pedidos/12-lai-emlurb-operacao-bombas-av-recife.md` | 3,0 | 2026-12-05 | **Canal oficial:** Portal da Transparência da Prefeitura do Recife, formulário "Pedido de Acess | sim (pendência) | — | 0 | PEDIDO | fica |
| `docs/pedidos/13-lai-cttu-cop-interdicoes-e-alertas-alagamento.md` | 2,8 | 2026-12-05 | **Canal oficial:** Portal da Transparência da Prefeitura do Recife, formulário "Pedido de Acess | sim (pendência) | — | 0 | PEDIDO | fica |
| `docs/pedidos/README.md` | 4,3 | 2026-12-05 | DME | sim (pendência) | — | 2: ONDA16-ESTADO-INICIAL.md, PENDENCIAS-DE-INFORMACAO.md | PEDIDO | fica |
| `docs/extratos/apac-climatologia.md` | 4,0 | 2026-11-30 | Extrato — Climatologia da APAC (bloco A da apresentação de 08/12/2026) | sim (prova de fonte) | — | 2: PROGRESSO.md, APRESENTACAO-0812.md | EXTRATO | fica |
| `docs/extratos/auditoria-conversao-mare.md` | 1,8 | 2026-11-22 | Auditoria — números de conversão de maré (onda 16, Fase 1.2, 2026-11-22) | sim (prova de fonte) | — | 2: 0009-referencia-vertical-mdt-mare.md, referencia-vertical.md | EXTRATO | fica |
| `docs/extratos/bombas-comportas.md` | 3,8 | 2026-11-29 | Bombas e comportas dos canais ao lado dos pontos (pendência 29) | sim (prova de fonte) | — | 9: ia:RELATORIO.md, ia:RELATORIO.md, PROGRESSO.md … | EXTRATO | fica |
| `docs/extratos/caminho-do-alerta-atual.md` | 8,1 | 2026-11-17 | Caminho do alerta: retrato antes da mudança (Etapa 0) | sim (prova de fonte) | — | 3: PROGRESSO.md, RELATORIO-ALERTA-20MIN.md, 0026-alerta-por-ponto-como-produto-principal.md | EXTRATO | fica |
| `docs/extratos/cemaden-ped-carga-2026-11-09.md` | 17,3 | 2026-11-15 | Cemaden PED — relatório da carga de 5 anos (2026-11-09) | sim (prova de fonte) | — | 2: EVENTOS-DE-CHUVA.md, VISAO-GERAL.md | EXTRATO | fica |
| `docs/extratos/cemaden-ped.md` | 6,8 | 2026-11-15 | Cemaden PED — levantamento, fuso e qualificação (2026-11-09) | sim (prova de fonte) | — | 4: INGESTAO.md, 0021-cemaden-ped-fonte-historica.md, 0022-chuva-do-ponto-maior-valor-entre-validas.md … | EXTRATO | fica |
| `docs/extratos/ckan-dados-vivos.md` | 2,2 | 2026-12-05 | CKAN do Recife — feeds "Dados Vivos" (156 e SEDEC), conferidos em 2026-12-05 | sim (prova de fonte) | — | 3: PROGRESSO.md, APRESENTACAO-0812.md, IBURA-PLANO-0812.md | EXTRATO | fica |
| `docs/extratos/consumidores-serie-horaria.md` | 2,6 | 2026-11-30 | Quem consome a série horária de chuva do ponto (decisão 2 do Lucas, 30/11/2026) | sim (prova de fonte) | — | 1: INGESTAO.md | EXTRATO | fica |
| `docs/extratos/cptec-wrf-arquivamento.md` | 4,5 | 2026-11-16 | Extrato — Investigação e proposta de arquivamento do WRF do CPTEC/INPE | sim (prova de fonte) | — | 1: PROGRESSO.md | EXTRATO | fica |
| `docs/extratos/drenagem-ufpe.md` | 1,7 | 2026-11-29 | Drenagem do campus da UFPE: o que é público (pendência 28) | sim (prova de fonte) | — | 3: PROGRESSO.md, PENDENCIAS-DE-INFORMACAO.md, 11-lai-ufpe-drenagem-campus.md | EXTRATO | fica |
| `docs/extratos/emlurb-156/RELATORIO-156.md` | 7,9 | 2026-11-21 | Central 156 da EMLURB: o que a base tem, antes de qualquer conta | sim (prova de fonte) | — | 2: MODELO-DISPONIBILIDADE-GALERIA.md, 09-lai-emlurb-limpeza-preventiva.md | EXTRATO | fica |
| `docs/extratos/emlurb-156/entupimento/RESULTADOS.md` | 8,7 | 2026-11-22 | Entupimento e limpeza pela Central 156: resultados | sim (prova de fonte) | — | 2: MODELO-DISPONIBILIDADE-GALERIA.md, PRE-REGISTRO-ENTUPIMENTO-156.md | EXTRATO | fica |
| `docs/extratos/emlurb-156/lacrado/LEIA-ME.md` | 0,8 | 2026-11-21 | Chamados de alagamento da Central 156 (lacrados) | sim (prova de fonte) | — | 0 | EXTRATO | fica |
| `docs/extratos/esig-drenagem/RELATORIO-PREENCHIMENTO.md` | 8,0 | 2026-11-21 | Cadastro de drenagem do ESIG (EMLURB): o que vem preenchido | sim (prova de fonte) | — | 3: PENDENCIAS-DE-INFORMACAO.md, PRE-REGISTRO-CAPACIDADE-GALERIA.md, 06-lai-emlurb-cadastro-microdrenagem.md | EXTRATO | fica |
| `docs/extratos/f41-porto-recife.md` | 6,3 | 2026-10-21 | Extrato — Ficha F-41 do Porto do Recife e RRNN do IBGE | sim (prova de fonte) | — | 6: PROGRESSO.md, FONTES-E-LICENCAS.md, PENDENCIAS-DE-INFORMACAO.md … | EXTRATO | fica |
| `docs/extratos/fase2-previsao-de-chuva-descoberta.md` | 9,4 | 2026-11-16 | Fase 2 — o que APAC, Cemaden e Open-Meteo oferecem para prever chuva | sim (prova de fonte) | — | 3: ia:README.md, PROGRESSO.md, 0024-avisos-oficiais-inmet.md | EXTRATO | fica |
| `docs/extratos/geocodificacao-ocorrencias.md` | 3,0 | 2026-11-16 | Geocodificação das ocorrências: cache e contagens de casamento | sim (prova de fonte) | — | 1: RELATORIO-GERAL-2026-11-16.md | EXTRATO | fica |
| `docs/extratos/hidrologia-recife.md` | 12,7 | 2026-10-21 | Extratos — hidrologia do Recife (parâmetros do modelo físico) | sim (prova de fonte) | — | 4: PROGRESSO.md, PARAMETROS-MODELO-FISICO.md, 0017-definicao-de-evento-de-chuva.md … | EXTRATO | fica |
| `docs/extratos/inmet-previsao-municipio.md` | 4,9 | 2026-11-22 | Previsão do INMET por município: o que a rota entrega (bloco A1 do prompt dos horizontes) | sim (prova de fonte) | — | 4: FONTES-E-LICENCAS.md, INGESTAO.md, RELATORIO-HORIZONTES.md … | EXTRATO | fica |
| `docs/extratos/lacunas-chuva-ponto.md` | 4,0 | 2026-11-16 | Lacunas da chuva por ponto (chuva-ponto-v4) | sim (prova de fonte) | — | 3: ia:RELATORIO.md, RELATORIO-GERAL-2026-11-16.md, 0022-chuva-do-ponto-maior-valor-entre-validas.md | EXTRATO | fica |
| `docs/extratos/limiares-por-serie.md` | 6,8 | 2026-11-30 | Limiares e contagens que dependem da série de chuva do ponto (bloco A2, 30/11/2026) | sim (prova de fonte) | — | 3: PROGRESSO.md, PRE-REGISTRO-REGRA-SO-CHUVA-2027.md, 0037-metodo-da-chuva-do-ponto.md | EXTRATO | fica |
| `docs/extratos/radar-apac.md` | 5,0 | 2026-11-17 | Extrato — Radar da APAC (Chã Grande): imagens, legenda e georreferenciamento | sim (prova de fonte) | — | 5: INGESTAO.md, RELATORIO-ALERTA-20MIN.md, 0040-gravar-ensembles-ao-vivo.md … | EXTRATO | fica |
| `docs/extratos/radar-stac-inpe.md` | 6,5 | 2026-12-12 | Extrato — Radares do STAC do INPE sobre Ibura | sim (prova de fonte) | — | 1: PROGRESSO.md | EXTRATO | fica |
| `docs/extratos/referencia-vertical.md` | 15,1 | 2026-11-22 | Extratos — referência vertical (MDT do PE3D × tábua de maré) | sim (prova de fonte) | — | 4: ia:RELATORIO.md, 0009-referencia-vertical-mdt-mare.md, 0030-alerta-unico-por-ponto.md … | EXTRATO | fica |
| `docs/extratos/reprise-eventos.md` | 22,8 | 2026-11-17 | Reprise de eventos reais (Etapa 4.1) | sim (prova de fonte) | — | 2: PROGRESSO.md, RELATORIO-ALERTA-20MIN.md | EXTRATO | fica |
| `docs/extratos/s2id-rmr.md` | 3,3 | 2026-10-21 | S2iD / Atlas Digital de Desastres — RMR (extrato) | sim (prova de fonte) | — | 0 | EXTRATO | fica |
| `docs/extratos/single-runs-ifs.md` | 5,0 | 2026-12-13 | Rodadas avulsas do ECMWF IFS 9 km: relatório da carga (V57, ADR 0048) | sim (prova de fonte) | — | 2: PROGRESSO.md, 0048-rodadas-avulsas-do-ifs-9km.md | EXTRATO | fica |
| `docs/APRESENTACAO-0812.md` | 7,6 | 2026-12-05 | Roteiro da apresentação de 08/12 (já passou) | não | — | 2: PROGRESSO.md, IBURA-PLANO-0812.md | HISTÓRICO | arquivo/APRESENTACAO-0812.md |
| `docs/IBURA-PLANO-0812.md` | 4,9 | 2026-12-05 | Plano de Ibura para 08/12; virou o estudo ibura-v0 | não | estudos/ibura-v0 | 2: PROGRESSO.md, APRESENTACAO-0812.md | HISTÓRICO | arquivo/IBURA-PLANO-0812.md |
| `docs/ONDA16-ESTADO-INICIAL.md` | 12,6 | 2026-11-22 | Estado no início da onda 16 | não | ONDA16-RELATORIO-FINAL.md | 3: PROGRESSO.md, PRE-REGISTRO-CAPACIDADE-EFETIVA.md, 0030-alerta-unico-por-ponto.md | HISTÓRICO | arquivo/ONDA16-ESTADO-INICIAL.md |
| `docs/ONDA16-FASE3-PONTOS.md` | 9,9 | 2026-11-23 | Relatório da onda 16, Fase 3 (código ainda cita) | não | ONDA16-RELATORIO-FINAL.md | 7: ia:RELATORIO-REGRESSAO.md, ia:RELATORIO.md, PROGRESSO.md … | HISTÓRICO | arquivo/ONDA16-FASE3-PONTOS.md |
| `docs/ONDA16-FASE7-COLETA.md` | 4,3 | 2026-11-23 | Relatório da onda 16, Fase 7 | não | ONDA16-RELATORIO-FINAL.md | 4: PROGRESSO.md, INGESTAO.md, ONDA16-RELATORIO-FINAL.md … | HISTÓRICO | arquivo/ONDA16-FASE7-COLETA.md |
| `docs/ONDA16-FASE8-TELAS.md` | 4,7 | 2026-11-28 | Relatório da onda 16, Fase 8 | não | ONDA16-RELATORIO-FINAL.md | 3: PROGRESSO.md, ONDA16-RELATORIO-FINAL.md, PARAMETROS-MODELO-FISICO.md | HISTÓRICO | arquivo/ONDA16-FASE8-TELAS.md |
| `docs/ONDA16-RELATORIO-FINAL.md` | 8,5 | 2026-11-29 | Relatório final da onda 16 | não | ESTADO-ATUAL.md | 1: PROGRESSO.md | HISTÓRICO | arquivo/ONDA16-RELATORIO-FINAL.md |
| `docs/PRONTIDAO-ACADEMICA.md` | 27,0 | 2026-10-21 | Prontidão para a banca, estado de outubro | não | ESTADO-ATUAL.md | 5: PROGRESSO.md, GLOSSARIO.md, PENDENCIAS-DE-INFORMACAO.md … | HISTÓRICO | arquivo/PRONTIDAO-ACADEMICA.md |
| `docs/RELATORIO-ALERTA-20MIN.md` | 11,0 | 2026-11-17 | Relatório da onda 10 (alerta de 20 min) | não | ADR 0030 e COMO-FUNCIONA.md | 2: PROGRESSO.md, caminho-do-alerta-atual.md | HISTÓRICO | arquivo/RELATORIO-ALERTA-20MIN.md |
| `docs/RELATORIO-GERAL-2026-11-16.md` | 19,6 | 2026-11-16 | Relatório geral e plano de 16/11 | não | ESTADO-ATUAL.md | 0 | HISTÓRICO | arquivo/RELATORIO-GERAL-2026-11-16.md |
| `docs/RELATORIO-REVISAO.md` | 27,1 | 2026-10-21 | Relatório final da revisão de outubro | não | — | 1: PROGRESSO.md | HISTÓRICO | arquivo/RELATORIO-REVISAO.md |
| `docs/REVISAO-CRITICA.md` | 24,9 | 2026-10-21 | Revisão crítica de outubro | não | — | 6: PROGRESSO.md, INTERPRETACAO-F1.md, MODELAGEM-IA.md … | HISTÓRICO | arquivo/REVISAO-CRITICA.md |
| `docs/REVISAO-INGESTAO-2026-11.md` | 14,5 | 2026-11-15 | Revisão da ingestão de 08/11 (ADRs 0018 a 0020) | não | sistema/INGESTAO.md e ADRs 0018–0020 | 5: INGESTAO.md, 0018-vinculo-estacao-ponto-com-raio-maximo.md, 0019-rotulo-multifonte-com-confianca.md … | HISTÓRICO | arquivo/REVISAO-INGESTAO-2026-11.md |
| `docs/ROADMAP-REVISAO.md` | 11,2 | 2026-10-21 | Backlog de outubro; trocado pelas ondas | não | ESTADO-ATUAL.md | 3: PROGRESSO.md, PENDENCIAS-DE-INFORMACAO.md, RELATORIO-REVISAO.md | HISTÓRICO | arquivo/ROADMAP-REVISAO.md |
| `docs/VISAO-GERAL.md` | 12,7 | 2026-11-15 | Visão geral de 11/10; substituída por COMO-FUNCIONA.md | não | COMO-FUNCIONA.md | 1: PROGRESSO.md | HISTÓRICO | arquivo/VISAO-GERAL.md |
| `docs/arquitetura/ai.md` | 7,7 | 2026-10-21 | Arquitetura da ia em 11/10 (descreve modelos que saíram) | não | COMO-FUNCIONA.md e README da ia | 1: RELATORIO-REVISAO.md | HISTÓRICO | arquivo/arquitetura/ai.md |
| `docs/arquitetura/api.md` | 10,4 | 2026-10-21 | Arquitetura da api em 11/10; trocada por COMO-FUNCIONA | não | COMO-FUNCIONA.md | 1: RELATORIO-REVISAO.md | HISTÓRICO | arquivo/arquitetura/api.md |
| `docs/arquitetura/front.md` | 7,0 | 2026-10-21 | Arquitetura do front em 11/10 | não | COMO-FUNCIONA.md | 1: RELATORIO-REVISAO.md | HISTÓRICO | arquivo/arquitetura/front.md |
| `docs/redesign/CONTRATO-novos-cenarios.md` | 11,0 | 2026-11-16 | Contrato do redesign de 16/11 | não | — | 3: CONTEXT.md, PROGRESSO.md, API.md | HISTÓRICO | arquivo/redesign/CONTRATO-novos-cenarios.md |
| `docs/redesign/F0-TELAS.md` | 6,9 | 2026-10-21 | Tabela de telas da F0 do redesign | não | — | 2: CONTEXT.md, PROGRESSO.md | HISTÓRICO | arquivo/redesign/F0-TELAS.md |
| `docs/redesign/HANDOFF-redesign.md` | 3,1 | 2026-10-21 | Handoff do redesign de 21/10 | não | — | 2: CONTEXT.md, REVISAO-INGESTAO-2026-11.md | HISTÓRICO | arquivo/redesign/HANDOFF-redesign.md |
| `docs/snapshots/2026-10-10-pos-carga.md` | 1,7 | 2026-11-15 | Manifesto do banco (hash e contagens); prova de dado | não | — | 1: REVISAO-INGESTAO-2026-11.md | HISTÓRICO | arquivo/snapshots/2026-10-10-pos-carga.md |
| `docs/snapshots/2026-10-10-pre-revisao.md` | 2,4 | 2026-11-15 | Manifesto do banco; prova de dado | não | — | 4: PROGRESSO.md, MODELAGEM-IA.md, 0005-escolha-do-banco.md … | HISTÓRICO | arquivo/snapshots/2026-10-10-pre-revisao.md |
| `docs/snapshots/2026-10-10-primeira-carga.md` | 15,6 | 2026-11-15 | Relatório da primeira carga; prova de dado | não | — | 4: PROGRESSO.md, MEMO-ESCASSEZ-DE-ROTULO.md, auditoria-conversao-mare.md … | HISTÓRICO | arquivo/snapshots/2026-10-10-primeira-carga.md |
| `docs/snapshots/2026-10-10-troca-de-imagem.md` | 3,1 | 2026-11-15 | Troca da imagem do banco; prova de dado | não | — | 5: ia:README.md, PROGRESSO.md, PRONTIDAO-ACADEMICA.md … | HISTÓRICO | arquivo/snapshots/2026-10-10-troca-de-imagem.md |
| `docs/snapshots/2026-11-08-mapi_db-pos-recarga.md` | 1,4 | 2026-11-15 | Manifesto pós-recarga; prova de dado | não | — | 1: REVISAO-INGESTAO-2026-11.md | HISTÓRICO | arquivo/snapshots/2026-11-08-mapi_db-pos-recarga.md |
| `docs/snapshots/2026-11-08-pre-recarga.md` | 1,9 | 2026-11-15 | Manifesto pré-recarga; prova de dado | não | — | 1: INGESTAO.md | HISTÓRICO | arquivo/snapshots/2026-11-08-pre-recarga.md |
| `docs/PROMPT-CLAUDE-WEB.md` | 29,7 | 2026-10-21 | Prompt antigo para o claude.ai; descreve o sistema de 11/10; ninguém aponta para ele | não | COMO-FUNCIONA.md | 0 | APAGAR | **apagar** (proposta) |

## Tabela — projeto-mapi-ai

Destino: caminho novo a partir de `docs/` (api) ou da raiz (ia); "fica" = não muda de lugar.

| Caminho | KB | Última alteração | Assunto | Descreve o sistema hoje? | Substituído por | Quem aponta | Classe | Destino |
|---|---:|---|---|---|---|---|---|---|
| `README.md` | 11,8 | 2026-11-21 | README do repositório; ganha a seção "Modelos: o que existe e o que está no ar" | sim | — | 1: GUIA-DO-PROJETO-IA.md | VIVO | fica |
| `reports/v4/rain/RELATORIO.md` | 8,3 | 2026-11-22 | rain_v1: o modelo de chuva no ar | sim | — | 11: PROGRESSO.md, GUIA-DO-PROJETO-IA.md, README.md … | VIVO · rain-v1 | fica |
| `analysis/fase2/README.md` | 0,8 | 2026-11-16 | Medidas da descoberta da previsão de chuva (fica ao lado dos dados) | não (registro de estudo) | — | 0 | ESTUDO · descoberta-previsao-chuva | fica |
| `avaliacao/README.md` | 4,6 | 2026-10-11 | Código da avaliação F1 (fica ao lado do código) | não (registro de estudo) | — | 3: PRONTIDAO-ACADEMICA.md, RELATORIO-REVISAO.md, ai.md | ESTUDO · avaliacao-f1 | fica |
| `avaliacao/opcao_b/README.md` | 1,1 | 2026-11-16 | Avaliação estratificada, opção B (ADR 0025) | não (registro de estudo) | — | 0 | ESTUDO · rotulo-estratificado | fica |
| `reports/RELATORIO-REGRESSAO.md` | 10,8 | 2026-11-28 | Alerta por regressão (onda 13); a tela Modelo cita | não (registro de estudo) | — | 4: GUIA-DO-PROJETO-IA.md, README.md, PROGRESSO.md … | ESTUDO · alerta-regressao | fica |
| `reports/baseline_regressao.md` | 1,9 | 2026-11-21 | Linha de base do alerta por regressão | não (registro de estudo) | — | 1: PROGRESSO.md | ESTUDO · alerta-regressao | fica |
| `reports/calibracao/RELATORIO.md` | 1,9 | 2026-11-23 | Calibração inversa: nenhum κ adotado | não (registro de estudo) | — | 1: PRE-REGISTRO-CALIBRACAO-INVERSA.md | ESTUDO · capacidade-galeria | fica |
| `reports/cqr/RELATORIO.md` | 3,0 | 2026-11-28 | CQR do rain_v1 | não (registro de estudo) | — | 4: RELATORIO-REGRESSAO.md, PROGRESSO.md, ONDA16-RELATORIO-FINAL.md … | ESTUDO · cqr-rain-v1 | fica |
| `reports/day_risk/RELATORIO.md` | 5,5 | 2026-11-22 | Dia de risco não vence a climatologia | não (registro de estudo) | — | 5: PROGRESSO.md, GUIA-DO-PROJETO-IA.md, PROGRESSO.md … | ESTUDO · dia-de-risco | fica |
| `reports/fase13/RELATORIO.md` | 6,4 | 2026-11-29 | Física dos canais: critério de adoção | não (registro de estudo) | — | 5: PROGRESSO.md, PRE-REGISTRO-FISICA-CANAIS.md, 0035-fisica-dos-canais-e-dos-pontos.md … | ESTUDO · fisica-canais | fica |
| `reports/fase15/checagem_ibura.md` | 5,5 | 2026-11-30 | Checagem do portão de Ibura (Fase 15) | não (registro de estudo) | — | 4: PROGRESSO.md, IBURA-PLANO-0812.md, 0037-metodo-da-chuva-do-ponto.md … | ESTUDO · validacao-2027 | fica |
| `reports/fase15/checagem_mascarenhas.md` | 3,3 | 2026-11-30 | Checagem do portão de Mascarenhas (Fase 15) | não (registro de estudo) | — | 1: PROGRESSO.md | ESTUDO · validacao-2027 | fica |
| `reports/fatores/RELATORIO.md` | 6,0 | 2026-11-23 | Maré e limpeza no balde em 5 anos | não (registro de estudo) | — | 4: PROGRESSO.md, ONDA16-FASE3-PONTOS.md, PRE-REGISTRO-FISICA-CANAIS.md … | ESTUDO · fatores-mare-limpeza | fica |
| `reports/generico/RELATORIO.md` | 9,3 | 2026-11-30 | Balde genérico não passa | não (registro de estudo) | — | 4: PROGRESSO.md, 0036-balde-generico.md, 2026-11-30-balde-generico.md … | ESTUDO · balde-generico | fica |
| `reports/ibura_v0/RELATORIO.md` | 5,8 | 2026-12-05 | Chuva × maré em Ibura | não (registro de estudo) | — | 5: APRESENTACAO-0812.md, PRE-REGISTRO-IBURA-V0.md, 12-lai-emlurb-operacao-bombas-av-recife.md … | ESTUDO · ibura-v0 | fica |
| `reports/indice/RELATORIO.md` | 2,9 | 2026-11-23 | Índice caixa branca, só comparação | não (registro de estudo) | — | 2: RELATORIO-REGRESSAO.md, PRE-REGISTRO-INDICE-CAIXA-BRANCA.md | ESTUDO · indice-caixa-branca | fica |
| `reports/perfil_chuva/RELATORIO.md` | 2,1 | 2026-11-23 | Prever o pico de 10 min | não (registro de estudo) | — | 1: PRE-REGISTRO-PERFIL-CHUVA.md | ESTUDO · perfil-chuva | fica |
| `reports/radar/CONFERENCIA.md` | 5,4 | 2026-11-30 | Conferência da legenda do radar | não (registro de estudo) | — | 3: PROGRESSO.md, 0050-radar-apac-pseudo-dbz-e-trava-do-0033.md, 10-apac-duas-unas-limiares-e-fuso.md | ESTUDO · radar-r1 | fica |
| `reports/radar/DIAGNOSTICO.md` | 8,8 | 2026-11-30 | Diagnóstico da leitura do radar | não (registro de estudo) | — | 2: PROGRESSO.md, PRE-REGISTRO-RADAR-R1-UTILIDADE.md | ESTUDO · radar-r1 | fica |
| `reports/rain_raio/RELATORIO.md` | 3,4 | 2026-12-05 | Raio da chuva no treino: vence a mais próxima | não (registro de estudo) | — | 1: PRE-REGISTRO-RAIO-RAIN.md | ESTUDO · raio-rain | fica |
| `reports/rain_v1b/SIMULACAO.md` | 5,9 | 2026-11-17 | Simulação do dado como chega (rain_v1b) | não (registro de estudo) | — | 3: PROGRESSO.md, RELATORIO.md, RELATORIO-ALERTA-20MIN.md | ESTUDO · alerta-20min | fica |
| `reports/rain_v2/RELATORIO-FASE6.md` | 3,9 | 2026-12-13 | rain_v2 fase 6 (onda 20, em andamento) | não (registro de estudo) | — | 1: 0049-rotulos-e-bases-do-rain-v2.md | ESTUDO · rain-v2 | fica |
| `reports/rain_v3/RELATORIO.md` | 5,5 | 2026-11-30 | rain_v3 com a estação mais próxima | não (registro de estudo) | — | 3: APRESENTACAO-0812.md, PRE-REGISTRO-RAIO-RAIN.md, PRE-REGISTRO-REGRA-SO-CHUVA-2027.md | ESTUDO · rain-v3 | fica |
| `reports/reconstrucao/RELATORIO.md` | 2,8 | 2026-11-23 | Quantos alertas em 5 anos | não (registro de estudo) | — | 2: RELATORIO-REGRESSAO.md, 0032-capacidade-efetiva-e-pico-da-chuva.md | ESTUDO · reconstrucao-5-anos | fica |
| `reports/replicavel/RELATORIO.md` | 5,1 | 2026-12-05 | Deixar um ponto de fora: negativo | não (registro de estudo) | — | 2: GUIA-DO-PROJETO-IA.md, PRE-REGISTRO-MODELO-REPLICAVEL.md | ESTUDO · modelo-replicavel | fica |
| `reports/suscetibilidade/RELATORIO.md` | 2,6 | 2026-12-05 | Suscetibilidade: descritiva, vence o HAND | não (registro de estudo) | — | 1: PRE-REGISTRO-SUSCETIBILIDADE.md | ESTUDO · suscetibilidade | fica |
| `reports/v4/rain_v2/RELATORIO.md` | 3,1 | 2026-11-29 | rain_v2 com satélite (onda 16): só comparação | não (registro de estudo) | — | 3: APRESENTACAO-0812.md, ONDA16-FASE6-SATELITE-RADAR.md, ONDA16-RELATORIO-FINAL.md | ESTUDO · satelite-rain-v2 | fica |
| `.claude/mapi/PROGRESSO.md` | 11,9 | 2026-11-22 | Progresso do IN1165 (último em 22/11); o estado geral fica no PROGRESSO da api | não | PROGRESSO da api | 19: CONTEXT.md, PROGRESSO.md, CONTRIBUTING.md … | HISTÓRICO | fica |
| `GUIA-DO-PROJETO-IA.md` | 31,9 | 2026-12-05 | Guia didático de 05/12; boa parte descreve XGBoost e LSTM, que saíram do serviço em 21/11 | não | README (seção Modelos) e reports/README.md | 0 | HISTÓRICO | docs/arquivo/GUIA-DO-PROJETO-IA.md |
| `reports/synthetic_ground_truth.md` | 2,8 | 2026-11-15 | Fórmula do rótulo sintético (modelos v3 e anteriores); o código ainda cita | não | — | 4: PROGRESSO.md, GUIA-DO-PROJETO-IA.md, README.md … | HISTÓRICO | fica |
| `reports/v3/RELATORIO.md` | 6,4 | 2026-11-16 | Modelo v3 (rótulo sintético), saiu do serviço em 21/11 | não | reports/v4/rain (rain_v1) e alerta único | 1: PROGRESSO.md | HISTÓRICO | fica |
| `reports/v4/RELATORIO.md` | 6,7 | 2026-11-16 | Modelo v4, Fase 4 (rótulo pelo balde), saiu do serviço em 21/11 | não | alerta único (ADR 0030) | 0 | HISTÓRICO | fica |

## Proposta de apagar

| Arquivo | Motivo |
|---|---|
| `docs/PROMPT-CLAUDE-WEB.md` | Prompt para o claude.ai gerar um HTML; descreve o sistema de 11/10 (XGBoost no ar, sem alerta único); nenhum documento aponta para ele; o `COMO-FUNCIONA.md` cobre o mesmo assunto. Continua no histórico do git. |

Nada mais é proposto para apagar. Rascunhos duplicados e snapshots temporários não foram achados: os 6 arquivos de
`docs/snapshots/` são manifestos de dump do banco, com hash e contagem, e servem de prova de dado. Vão para o arquivo.

## Acréscimos depois do inventário

O retrato acima é de 13/12/2026 e não muda. Documentos novos entram aqui, uma linha cada.

| Arquivo | Data | Classe | PR |
|---|---|---|---|
| `docs/estudos/rain-v2/RESULTADO-RAIN-V2-TESTE.md` | 2026-12-14 | ESTUDO · rain-v2 | api #121 |
| `docs/estudos/rain-v2/VEREDITO-RAIN-V2.md` | 2026-12-14 | ESTUDO · rain-v2 | onda 21, fase 5 |
| `docs/estudos/chuva-acumulada/` (README, RESULTADO-FASES-0-1, CONCILIACAO-TABELA, LACUNAS-FEED-AO-VIVO, PERGUNTAS-LUCAS) | 2026-12-14 | ESTUDO · chuva-acumulada | api #122, #123, #124 |
| `docs/adr/0051-regra-de-acumulado-do-evento-r-acum.md` | 2026-12-14 | DECISÃO (proposto, rascunho) | api #124 |
| ia `analysis/chuva-acumulada/README.md` | 2026-12-14 | ESTUDO · chuva-acumulada | ia #49 |
