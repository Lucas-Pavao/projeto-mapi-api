# CKAN do Recife — feeds "Dados Vivos" (156 e SEDEC), conferidos em 2026-12-05

- Conjunto: `demandas-dos-cidadaos-e-servicos-dados-vivos-recife` (dados.recife.pe.gov.br), licença ODbL.
- A descrição promete "eventos registrados no dia atual, com delay de até 15 minutos"; o que é anterior ao dia vai para as
  bases históricas.
- Origem da pergunta: o relatório colado pelo Lucas em 05/12 recomenda arquivar esses feeds a cada 15 min, como base dos
  rótulos de 2027.

## O que se viu (05/12/2026, ~14h30 UTC)

| Recurso | id | Linhas | Data mais nova no arquivo | SHA-256 do CSV baixado |
|---|---|---|---|---|
| Solicitações 156 — atendimentos da EMLURB | `f3b3a0ab-ac8f-4fe8-a1cc-c3afdd20081a` | 103 | 23/01/2025 | `e26f80dd…8732c48` |
| SEDEC Solicitações Tempo Real | `2f8f3a95-c8dc-41dd-b396-e586276fed5c` | 173 | 29/03/2023 | `38f27586…5d9066c` |
| SEDEC Vistorias Tempo Real | `d7c98300-5043-4d6c-92d7-20a519b25366` | 1 | 25/10/2021 | `0e1fb9ec…a51a519` |

- Fontes: `package_show`, `datastore_search` (ordenado pela data, decrescente) e o download do arquivo (302 para
  `ckan-storage-download.app.emprel.gov.br`). O `last_modified` dos recursos é 04/03/2026.
- Cada recurso aparece **duas vezes** no conjunto, com outro id e o mesmo conteúdo (por exemplo, `c394160a-…` = `f3b3a0ab-…`).
- **Conclusão: os três feeds estão parados.** Hoje não há dado do dia para arquivar. A afirmação do relatório colado ("só o
  dia atual, atraso ≤ 15 min") vale para a descrição do portal, não para o conteúdo.

## O que foi feito

- Arquivador na api (V54, `CkanVivoArchiveServiceImpl`): a cada 15 min baixa os três arquivos e grava o conteúdo **só quando o
  SHA-256 muda**. O mesmo conteúdo conta uma visita a mais (`times_seen`, `last_seen_at`). Custo: três downloads de poucos KB.
  Se a EMPREL voltar a atualizar, o conteúdo de cada dia fica guardado.
- Desligar: `CKAN_VIVO_ENABLED=false`.
- Consulta: `SELECT resource_id, first_seen_at, last_seen_at, times_seen, line_count FROM ckan_live_snapshot ORDER BY 1, 2;`

## Pendente

- Perguntar à EMPREL (dados abertos) se os feeds foram descontinuados e onde estão as bases históricas da SEDEC com hora. É um
  contato institucional: fica com o Lucas.
