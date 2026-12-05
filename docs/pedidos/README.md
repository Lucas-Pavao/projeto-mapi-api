# Pedidos institucionais (ADR 0009 — referência vertical)

Rascunhos para o Lucas revisar, completar os campos entre colchetes e enviar. Nenhum foi enviado.
Objetivo comum: fechar o desnível Δ entre o Nível de Redução (NR) da DHN no Porto do Recife e o
datum altimétrico do MDT do PE3D, sem o qual o MAPi não compara cota da rua com maré (ADR 0009).

| Arquivo | Destino | O que pede | Destrava |
|---|---|---|---|
| `01-chm-dhn-ficha-f41-recife.md` | Centro de Hidrografia da Marinha (CHM/DHN) e BNDO | ~~Ficha F-41~~ (obtida em 2026-10-11; `docs/extratos/f41-porto-recife.md`). Desde 2026-11-22 também as **constantes harmônicas da estação 30645**. Resta: autorização para reutilizar as tábuas 2021–2026 | publicar os CSVs de maré derivados |
| `02-ibge-rn-maregrafo-nmm-recife.md` | IBGE — Coordenação de Geodésia | **Opcional desde 2026-10-11**: confirmar que as RN 2603F e 393T do BDG são as da F-41; NMM local no SGB | só confirma Δ = +0,821 m (o item E já veio do BDG) |
| `03-pe3d-relatorio-tecnico-mdt.md` | Governo de Pernambuco — PE3D | Relatório técnico do LiDAR/MDT 2016: datum vertical, modelo geoidal, precisão, data dos voos | **opcional desde 2026-10-11** (refluxo fora do escopo, ADR 0009 emenda 2): termo de uso para publicar a camada; viés MDT↔SGB se o refluxo voltar |
| `04-defesa-civil-tolerancia-falso-alarme.md` | Defesa Civil do Recife | Taxa de falso alarme aceitável por ponto/mês para Moderado e Alto; antecedência útil | limiares MEDIUM/HIGH (MODELAGEM-IA, decisão 6) |
| `05-lai-defesa-civil-registros-alagamento.md` | Defesa Civil do Recife (via LAI, Portal da Transparência) | Registros de alagamento 2021-01 a 2026-10 com data e hora, endereço/coordenada, COBRADE, bairro, lâmina e duração (CSV, anonimizado) | rótulos com hora e local para validar a previsão (MEMO-ESCASSEZ-DE-ROTULO, opção C; F4-IA-12) |
| `06-lai-emlurb-cadastro-microdrenagem.md` | EMLURB / URB Recife (via LAI, Portal da Transparência; destinatário a confirmar no formulário) | Cadastro de microdrenagem nos entornos de Derby, Imbiribeira, Ibura e CIn-UFPE: traçado, diâmetros, cotas de fundo, soleiras/exutórios, ano de implantação e referencial vertical (CSV/GeoJSON/SHP) | cota de fundo e diâmetro (`f` e soleira com fonte; PRE-REGISTRO §10, item 9; PRONTIDAO §5.2, T6) |
| `08-lai-jaboatao-cadastro-microdrenagem.md` | Prefeitura do Jaboatão (e-SIC da Ouvidoria → Secretaria de Infraestrutura) | Só arquivos existentes: vetoriais do mapa do cadastro de drenagem do PMSB 2023 e plantas as-built num quadrado de 600 m em JABOATAO_CENTRO | capacidade da galeria em Jaboatão (prompt 1) |
| `10-apac-duas-unas-limiares-e-fuso.md` | APAC (Diretoria de Hidrometeorologia) | Unidade e referência dos limiares 200/230/330 do Rio Duas Unas (estação 260790119H); fuso do campo `Data-hora` do "meteorologia24h"; existência de série histórica; radar (desde 2026-12-01): legenda oficial, geometria da imagem, termo de uso e histórico do CAPPI | limiares do Duas Unas só na tela até confirmar (Fase 7.6); tirar a APAC meteorologia da quarentena (Fase 7.1); refazer a conferência do radar com legenda e posição com fonte |
| `11-lai-ufpe-drenagem-campus.md` | UFPE (Fala.BR → SINFRA e SPO) | Só arquivos existentes: as-built da drenagem num quadrado de 600 m no CIn, anexos de drenagem do Mapeamento de danos de 2022 e registros de limpeza 2021–2026 | capacidade do CIn com fonte (pendência 28; Fase 13, regra C) |
| `12-lai-emlurb-operacao-bombas-av-recife.md` | EMLURB (via LAI) | Operação da estação de bombeamento da Av. Recife 2021–2026: liga/desliga, falhas (11/07/2022), nível do poço, capacidade e obras de 2024–2026 | separar alagamento por falha de bomba (onda 18, `reports/ibura_v0/`) |
| `13-lai-cttu-cop-interdicoes-e-alertas-alagamento.md` | CTTU e COP/EMPREL (via LAI) | Interdições por alagamento com hora; alertas "flood" do Waze for Cities e ocorrências do COP nos quadrados de 1 km dos 4 pontos | rótulo com hora (onda 18) |
| `09-lai-emlurb-limpeza-preventiva.md` | EMLURB (via LAI, Portal da Transparência) | Ordens de serviço, cronograma e volume retirado da limpeza preventiva de galerias, bocas de lobo e canaletas, 2021–2026, nas bacias dos 4 pontos | taxa de limpeza preventiva do modelo de estados (prompt 3) |

Ao receber as respostas: guardar os PDFs em `docs/extratos/` (extrair só uma vez) e atualizar o ADR 0009.
