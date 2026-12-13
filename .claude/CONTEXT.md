# Contexto compartilhado da revisão MAPi

Atualizado por acréscimo. Estado oficial de tarefas: `.claude/mapi/PROGRESSO.md`.

## Parte estável (ler sempre)
- Glossário: `docs/sistema/GLOSSARIO.md`. Skills: `.claude/skills/mapi-*`.
- Convenções-fonte: `agents.md`, `GEMINI.md` (api); `AGENTS.md`, `GEMINI.md` (front). AI não tem.
- Repositórios irmãos: `../projeto-mapi-ai`, `../projeto-mapi-front`, `../projeto-mapi`
  (= projeto-mapi-sensores, antigo MAPI Edge, descontinuado).
- Rasters PE3D: `../Modelo digital de terreno (RASTER)/` — 48 zips MDT, ~1,1 GB.

## MCPs (2026-10-10)
Nenhum MCP essencial carregado (Filesystem, Git, GitHub, PostgreSQL, Context7 ausentes).
Substitutos: Bash cobre Filesystem e Git; `psql` e `docker` presentes; `gh` ausente (PRs
não podem ser abertos daqui); WebFetch disponível para Fetch. Ausentes sem substituto:
Context7 (documentação consultada via web), Prometheus/Grafana MCP (consultar via HTTP
quando a stack estiver de pé), Playwright MCP (há claude-in-chrome como alternativa para
screenshots). Ferramentas ausentes no host: `mvn` (usar `./mvnw`), `k6` (usar container),
GDAL/rasterio (usar container).
O que deixou de ser verificado na F0 por isso: schema real do banco, tamanho das
hypertables, EXPLAIN — nenhum container do banco estava rodando.

## Decidido
- 2026-10-10: estado e docs transversais no projeto-mapi-api (ver PROGRESSO.md).

## Em aberto
- Perguntas 1–7 do PROGRESSO.md (fuso, arquitetura alvo, fonte única do schema,
  Testcontainers, WIP do front, glossário ⚠, repo Edge).

## Acréscimo 2026-10-10 (fim da Fase 1)
- Decidido: ADRs 0001 (UTC), 0002 (camadas), 0003 (Flyway), 0004 (Testcontainers); front pode ser
  editado sobre o WIP; glossário v1 confirmado; MAPI Edge descontinuado.
- Estado: Fase 1 concluída. Leia só `docs/HANDOFF-fase-1.md`, `docs/handoff/fase-1.json` e
  `docs/MATRIZ-PRIORIDADE-FASE-1.md`. Os relatórios brutos em `docs/revisao/fase-1/` não atravessam
  para a Fase 2 (consultar só um trecho, se um item exigir).
- Banco local sem histórico (snapshot `3ace3cde…`). Imagem local `timescale/timescaledb:latest-pg16`
  = PG 16.14 + TimescaleDB 2.27.2, sem PostGIS.
- Em aberto: perguntas 8–12 do PROGRESSO.md.
- Limite de uso: 3 subagentes caíram por limite semanal; retomar via SendMessage preserva o contexto.

## Acréscimo 2026-10-10 (primeira carga)
- **Rodar o compose sempre a partir da worktree `integracao/fase-2`** com `-p projeto-mapi-api`
  (volume `projeto-mapi-api_postgres_ha_data`). O checkout principal está na branch de documentação
  `revisao/fase-0`, cujo compose ainda aponta a imagem antiga e um volume antigo — usá-lo criou por
  engano um volume vazio (removido em 2026-10-10 após conferir 0 tabelas).
- Banco local agora tem V1–V10 e a primeira carga (snapshot pré-migração `35dccf45…`).
- CKAN é 100% precisão DAY → regra prévia troca a tarefa principal para a diária (corte 06:00).

## Acréscimo 2026-10-10 (fim das Fases 2 e 3)
- Ler só: `docs/HANDOFF-fase-2.md`, `docs/HANDOFF-fase-3.md`, `docs/handoff/fase-{2,3}.json`,
  `docs/estudos/avaliacao-f1/MODELAGEM-IA.md` e `docs/estudos/avaliacao-f1/MEMO-ESCASSEZ-DE-ROTULO.md`.
- Integração: `integracao/fase-2` @ e27755b (worktree no scratchpad `wt-integ`), V1–V13, 218 testes.
- Bloqueio central: pergunta 28 (F1 físico+emulador × F2 rótulo ampliado). Sem ela, a Fase 4 não começa.
- Autorização durável do Lucas para implementar/decidir no escopo; registrar tudo aqui e no PROGRESSO.

## Acréscimo 2026-10-21 (redesign, sessão encerrada)
- Ler só: `docs/arquivo/redesign/HANDOFF-redesign.md` e `docs/arquivo/redesign/F0-TELAS.md`. Contrato: `docs/openapi/redesign-telas.yaml` na branch `feat/redesign-f2` (versão corrigida).
- Decidido: ADRs 0010–0015 e 0016 (MapStruct) aprovados; perguntas 32–46 respondidas.
- Branches locais, sem push: api `docs/redesign-f0` e `feat/redesign-f2`; ia `feat/simulate-bucket`; front `feat/redesign-f1` e `feat/redesign-f3`.
- Banco real sem V16–V20: não subir o compose com a branch da F2 sem dump e aprovação.
- F6 e PWA ficam para depois da F5.


## Acréscimo 2026-11-16 (novos cenários, sem push)
- Branches `feat/novos-cenarios` em api (worktree `.claude/worktrees/novos-cenarios`), front (worktree idem) e ia. Contrato: `docs/arquivo/redesign/CONTRATO-novos-cenarios.md`.
- Divergências do canvas (versão 36) com os docs, a decidir pelo Lucas: KPI "horas de chuva forte" (no doc são eventos); subtítulo "Abril 2022 → hoje" (dados out/2021 → out/2026); linha 25 mm/h (doc: 25,15).
- Limitação aberta: na inferência, a chuva de 24 h enviada ao modelo vem do Open-Meteo (o treino usou chuva medida).

## Acréscimo 2026-12-12 (onda 20, rain_v2)
- Plano completo do rain_v2 no PROGRESSO.md ("Onda 20"). Worktree da onda: `../.worktrees/api-onda20`.
- A pilha roda neste computador (`mapi-db`, `mapi-api`, `mapi-ai`, `mapi-front`); banco `mapi_db`, usuário `mapi_user`.
- **Ordem de merge:** #106 (V55 já aplicada no banco) antes do #107 (V56). Ensembles nasceu V55 e foi renumerada.
- Python: o do sistema não tem pip nem venv. Para ferramenta avulsa, usar
  `../projeto-mapi-ai/.venv/bin/python -m pip install --target <pasta> <pacote>` e `PYTHONPATH=<pasta>`, sem mexer no venv.
- `gh` funciona neste host (o acréscimo de 2026-10-10 dizia o contrário).
