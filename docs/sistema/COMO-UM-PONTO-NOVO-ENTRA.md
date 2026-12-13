# Como um ponto novo entra no MAPi (texto curto para a dissertação)

Onda 19, 05/12/2026. Vale para a receita da ficha. O modelo replicável não foi adotado (ADR 0039).

1. **Coordenada no eixo da via.** O ponto entra pelo lugar citado (rua, número, cruzamento), projetado no eixo da via do
   OpenStreetMap (regra R1 da Fase 3). Nenhuma data ou intensidade de notícia vira valor.
2. **Chuva do ponto.** A série de 10 min sai da estação válida mais próxima a até 5 km (ADR 0037), para qualquer coordenada,
   sem configuração. Sem estação a 5 km, o ponto fica "sem dado", nunca "sem alerta".
3. **Ficha do lugar.** `tools/terreno/run.sh ficha` com a coordenada em `COORDENADAS=` calcula os 13 descritores do MDT, do
   ESIG e do OSM pela mesma receita dos outros pontos (`docs/sistema/FICHA-DO-LUGAR.md`). O que falta sai com o motivo (`SEM_TERRENO`,
   `SEM_CADASTRO_MI`, `TRAVA_AREA`), nunca com valor inventado.
4. **Conferência.**
   - Compara-se o HAND do ponto com o dos 28 lugares citados pela CTTU (`reports/suscetibilidade/`). Se o ponto for de outro
     tipo (HAND alto, campus, encosta), o modelo da planície não vale para ele: o CIn foi o caso que falhou.
   - A ficha de campo (`docs/campo/FICHA-BOCAS-DE-LOBO.md`, seção 6) confere a pista baixa, o canal e as bombas.
5. **Alerta em sombra.** O ponto entra no ciclo do alerta com a regra de chuva (alerta único e R60 gravados a cada 3 min) e
   é avaliado com os outros na validação de 2027. Nenhum número é ajustado para ele.
