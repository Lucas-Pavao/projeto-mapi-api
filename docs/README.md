# Documentação do MAPi — comece aqui

O MAPi acompanha 5 pontos de alagamento da Região Metropolitana do Recife: coleta chuva e maré, prevê a chuva das próximas
horas, simula a água na rua de cada ponto e mostra o nível de alerta num mapa. É o sistema de uma dissertação de mestrado,
por isso cada número tem fonte e cada avaliação foi registrada antes de rodar.

Para entender o projeto, leia dois arquivos:

1. [`COMO-FUNCIONA.md`](COMO-FUNCIONA.md): o sistema hoje, da coleta à tela, em até 3 páginas.
2. [`ESTADO-ATUAL.md`](ESTADO-ATUAL.md): o que está no ar, em teste e parado, e os próximos passos.

## Qual arquivo ler para cada pergunta

| Pergunta | Arquivo |
|---|---|
| Como o sistema funciona? | [`COMO-FUNCIONA.md`](COMO-FUNCIONA.md) |
| O que está no ar agora? | [`ESTADO-ATUAL.md`](ESTADO-ATUAL.md) |
| Quais rotas a API tem? | [`sistema/API.md`](sistema/API.md) |
| Quais tabelas existem? | [`sistema/MODELO-DE-DADOS.md`](sistema/MODELO-DE-DADOS.md) |
| De onde vem cada dado e como entra? | [`sistema/INGESTAO.md`](sistema/INGESTAO.md), [`sistema/FONTES-E-LICENCAS.md`](sistema/FONTES-E-LICENCAS.md) |
| De onde vem cada parâmetro do balde? | [`sistema/PARAMETROS-MODELO-FISICO.md`](sistema/PARAMETROS-MODELO-FISICO.md) |
| O que é chuva FORTE? | [`sistema/EVENTOS-DE-CHUVA.md`](sistema/EVENTOS-DE-CHUVA.md) |
| Como o terreno entra? | [`sistema/TERRENO-PE3D.md`](sistema/TERRENO-PE3D.md), [`sistema/FICHA-DO-LUGAR.md`](sistema/FICHA-DO-LUGAR.md) |
| Como entra um ponto novo? | [`sistema/COMO-UM-PONTO-NOVO-ENTRA.md`](sistema/COMO-UM-PONTO-NOVO-ENTRA.md) |
| Onde rodar a pilha em 2027? | [`sistema/OPERACAO-2027.md`](sistema/OPERACAO-2027.md) |
| O que significa um termo? | [`sistema/GLOSSARIO.md`](sistema/GLOSSARIO.md) |
| Por que foi decidido assim? | [`adr/`](adr/), um arquivo por decisão |
| O que foi testado, com que regra e o que deu? | [`estudos/`](estudos/), uma pasta por estudo |
| Como será a validação de 2027? | [`estudos/validacao-2027/`](estudos/validacao-2027/) e [`PRE-REGISTRO-REGRA-SO-CHUVA-2027.md`](PRE-REGISTRO-REGRA-SO-CHUVA-2027.md) |
| O que foi pedido a órgãos públicos? | [`pedidos/`](pedidos/) e [`pedidos/PENDENCIAS-DE-INFORMACAO.md`](pedidos/PENDENCIAS-DE-INFORMACAO.md) |
| O que cada fonte entrega, com data de acesso? | [`extratos/`](extratos/) |
| Quais modelos de IA existem? | [README da ia](https://github.com/Lucas-Pavao/projeto-mapi-ai/blob/main/README.md), seção "Modelos" |
| O que aconteceu em cada onda? | [`../.claude/mapi/PROGRESSO.md`](../.claude/mapi/PROGRESSO.md), índice no topo |
| Onde foi parar um arquivo antigo? | [`arquivo/DE-PARA.md`](arquivo/DE-PARA.md) |

## Pastas

| Pasta | O que tem |
|---|---|
| [`sistema/`](sistema/) | documentos que descrevem o sistema de hoje |
| [`adr/`](adr/) | decisões (ADR); os substituídos dizem por qual |
| [`estudos/`](estudos/) | pré-registro, resultado e relatório de cada avaliação, com um README de 5 linhas |
| [`pedidos/`](pedidos/) | ofícios, pedidos LAI e o que ainda depende de fora |
| [`extratos/`](extratos/) | trechos das fontes e relatórios de dados (parte é lida por código) |
| [`campo/`](campo/) | ficha de campo das bocas de lobo |
| [`arquivo/`](arquivo/) | planos, relatórios de ondas antigas e retratos que saíram da frente |
| `handoff/`, `openapi/`, `terreno/` | JSON de handoff, contratos OpenAPI e saídas do terreno (lidos por código) |
| `iamgens/`, `onda16/`, `horizontes/`, `apresentacao/`, `apresentacao-0812/`, `planilhas/` | imagens, fotos de tela, decks e planilhas |

Ficam na raiz de `docs/`, fora das pastas:

- `PRE-REGISTRO-REGRA-SO-CHUVA-2027.md`: o `scripts/modelo_card.py` da ia lê este caminho.
- `PRE-REGISTRO-RAIN-V2.md`: estudo da onda 20, ainda aberto; vai para `estudos/rain-v2/` quando a onda fechar.
- `INVENTARIO-DOCS.md`: o retrato de todos os documentos antes da reorganização de 13/12/2026.

## Como escrever aqui

Siga a skill `mapi-docs-style` (`.claude/skills/mapi-docs-style/SKILL.md`): português simples, todo número com fonte,
Mermaid para diagrama. Documento novo de sistema vai para `sistema/`; estudo novo ganha uma pasta em `estudos/` com o README
de 5 linhas; no fim de cada onda, atualize o `ESTADO-ATUAL.md` e uma linha no índice do `PROGRESSO.md`.
