# Operação até e durante a validação de 2027 — onde rodar a pilha sem desligar

- Data: 2026-12-05 · Status: **proposta**. Nada foi implantado fora da máquina atual (pedido do Lucas: "não implante nada fora da
  máquina atual sem o meu ok").
- Pedido: prompt da onda 19, seção "Operação".

## 1. Por que

- A pilha parou 4 vezes com a máquina desligada (PROGRESSO):

  | Buraco | Início (UTC) | Fim (UTC) | Duração |
  |---|---|---|---|
  | 1 | ~24/11 01h | 28/11 12h | ~4,5 dias |
  | 2 | 28/11 | 29/11 | — |
  | 3 | 30/11 23h47 | 01/12 11h29 | ~12 h |
  | 4 | 01/12 18h53 | 05/12 ~14h | ~3 dias e 19 h |

- Em 05/12 os contêineres passaram a `restart: unless-stopped`. Isso só ajuda se a máquina estiver ligada.
- A validação de 2027 conta os buracos à parte (`docs/estudos/validacao-2027/CONGELAMENTO-2027.md`). Com buracos de dias, a quadra chuvosa pode perder
  eventos inteiros.
- **Disco do notebook:** `/home` com 89% em uso (48 GB, 5,3 GB livres; `df -h`, 05/12). O terreno aborta com menos de 1,5 GB.

## 2. O que a pilha precisa (medido em 05/12/2026)

| Item | Valor | Fonte |
|---|---|---|
| Memória em uso | banco 4,6 GB (com cache), api 0,94 GB, ia 0,19 GB, front, Grafana e Prometheus 0,1 GB | `docker stats`, 05/12 |
| CPU | < 1% em repouso; picos nos ciclos de 3 min e nas coletas | `docker stats` |
| Banco | 12,5 GB (`postgres_mapi_data`) | `docker system df -v` |
| Imagens | ia 3,85 GB, TimescaleDB 4,38 GB, api 0,58 GB, Grafana 0,65 GB, Prometheus 0,41 GB | `docker images` |
| Rede | saída para Cemaden (PED, com credencial), ANA, APAC, INMET, Open-Meteo, CKAN e TabuaMare; entrada só HTTPS do front | `application.yml` |

Dimensionamento: **8 a 12 GB de RAM, 2 a 4 vCPU, 80 a 100 GB de disco** (banco + radar + folga até o fim de 2027). O banco usa
o que tiver de cache; com 8 GB, convém fixar `shared_buffers` em ~2 GB.

## 3. Opções

| Opção | Custo por mês | A favor | Contra |
|---|---|---|---|
| **A. Servidor do grupo ou da UFPE** (CIn/NTI) | R$ 0 para o projeto | dado e credenciais ficam na universidade; sem cartão de crédito; o orientador pode atestar a operação | depende de pedido institucional e de prazo da TI; janela de manutenção e acesso remoto a combinar |
| **B. VPS de baixo custo** (ex.: Contabo Cloud VPS 20: 6 vCPU, 12 GB, 100–200 GB) | ~€ 6 a 8 (preço mudou em 2026; promoções de Black Friday a ~US$ 7) [1] | cabe na medida da seção 2 com folga; x86, as imagens rodam como estão | pagamento em euro; datacenter fora do Brasil (latência irrelevante aqui); suporte básico; o preço pode mudar de novo |
| **C. Oracle Cloud Always Free** (Ampere A1, ARM) | R$ 0 | grátis | o limite caiu de 4 OCPU / 24 GB para **2 OCPU / 12 GB** em 2026 [2]; instância que passa do limite é encerrada; imagens precisam de build ARM; risco de recuperação de instância ociosa |
| **D. Hetzner** (CPX42, 8 vCPU, 16 GB) | € 59,49 a 69,99 depois dos aumentos de 2026 [3] | rede e painel bons | caro para o tamanho; criação de servidor restrita a clientes novos em 2026 [3] |
| **E. Continuar no notebook**, com mitigação | R$ 0 | nada muda | depende de a máquina ficar ligada; disco a 89%; sem nobreak, queda de energia derruba tudo |

[1] VPSBenchmarks, plano Cloud VPS 20, https://www.vpsbenchmarks.com/hosters/contabo/plans/cloud-vps-20 ; PricingSaaS,
alterações do 2º trimestre de 2026, https://pricingsaas.com/companies/contabo.main/diffs/2026Q2 ; Cybernews, Black Friday 2026,
https://cybernews.com/deals/contabo-vps-black-friday-deal-2026-is-live/ (acessos em 05/12/2026). Conferir o preço no site antes
de contratar.
[2] Oracle, "Always Free Resources", https://docs.oracle.com/iaas/Content/FreeTier/resourceref.htm (1.500 OCPU-hora e 9.000
GB-hora por mês); InfoQ, julho de 2026, https://infoq.com/news/2026/07/oracle-cloud-free-tier-limits/ (acessos em 05/12/2026).
[3] Hetzner, página de preços, https://www.hetzner.com/cloud/regular-performance/ ; AgentDeals, "Hetzner Cloud Pricing 2026",
https://agentdeals.dev/hetzner-pricing-2026 (acessos em 05/12/2026).

## 4. Recomendação

1. **Pedir já o servidor do grupo (A)**, pelo orientador. É o que dá menos problema para a dissertação: custo zero e operação
   atestável.
2. **Se a resposta não vier até 15/01/2027, contratar a B**, com cartão do Lucas. São ~€ 7 por mês por ~10 meses, ~€ 70 no
   total.
3. **Até a migração, mitigar a E:**
   - BIOS em "ligar ao voltar a energia";
   - suspensão desligada com a tampa fechada;
   - liberar disco;
   - nobreak, se houver.

C e D ficam de fora: C pelo risco de encerramento e pelo ARM, D pelo preço.

## 5. Passos da migração (para A ou B)

1. **Máquina:** Ubuntu LTS, Docker e o plugin compose; usuário sem senha de root; SSH só com chave; firewall liberando só 22 e
   443.
2. **Código:** clonar os 3 repositórios na main e subir com `scripts/implantar.sh`, que grava o commit nas imagens.
3. **Segredos:** `.env` copiado por SSH (Cemaden PED, ANA, `JWT_SECRET`, `POSTGRES_PASSWORD`), nunca pelo git. Trocar a senha
   padrão do banco.
4. **Banco:**
   - `pg_dump -Fc` na máquina atual, com SHA-256;
   - restaurar no servidor e conferir a contagem de linhas das tabelas principais (`observation`, `alert_point_cycle`,
     `flood_occurrence`).
   - A pilha antiga para **antes** do dump, para não ter dois coletores gravando.
5. **Radar e terreno:**
   - copiar o volume `/data/radar`;
   - copiar o `.pmtiles` do terreno (`public/terrain`, 33 MB).
6. **HTTPS:** Caddy ou nginx com Let's Encrypt na frente do front, num domínio do grupo ou num subdomínio gratuito. O banco e a
   ia ficam só na rede interna, como hoje (`127.0.0.1`).
7. **Backup diário:**
   - `pg_dump` às 04h locais para outro lugar (Drive do grupo, como o `backup-drive` de 10/11), com hash, guardando 14 dias;
   - um teste de restauração por mês.
8. **Vigia de fora:** um serviço gratuito de "ping" no `/health` da ia e no front, com e-mail para o Lucas se ficar fora mais de
   15 min.
9. **Corte:**
   - registrar no PROGRESSO a hora em que a pilha antiga parou e a nova começou (buraco declarado);
   - congelar depois, pelo `docs/estudos/validacao-2027/CONGELAMENTO-2027.md`, já no servidor.

## 6. O que depende do Lucas

- Pedido do servidor ao orientador ou à TI (A).
- Cartão e conta na B, se a A não vier.
- Domínio para o HTTPS.
