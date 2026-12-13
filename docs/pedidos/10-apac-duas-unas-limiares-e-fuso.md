**Canal:** formulário de contato da APAC ou e-mail da Diretoria de Meteorologia e Mudanças Climáticas [confirmar o endereço]
**Para:** APAC — Agência Pernambucana de Águas e Clima, Diretoria de Hidrometeorologia
**Assunto:** Referência dos limiares do Rio Duas Unas e fuso horário do serviço "meteorologia24h" — pesquisa acadêmica

> Redigido em 2026-11-23 (onda 16, Fases 7.1 e 7.6). **Não enviado.** O serviço `http://dados.apac.pe.gov.br:41120/meteorologia24h/`
> devolve, em 23/11/2026 00h25 (hora local), uma única estação: "[CEMADEN] Engenho Velho [H]", código 260790119H, descrita no campo
> `Dados_completos` como "JABOATAO DOS GUARARAPES (CENTRO) (CEMADEM)", rio "Rio Duas Unas", com `preAlertLevel` 200, `alertLevel` 230 e
> `floodLevel` 330, `Nivel` nulo e `chuva` 0, e `Data-hora` sem fuso. O MAPi mostra esses limiares na tela e não os usa em cálculo;
> os registros desse serviço estão em quarentena porque o fuso não foi confirmado (`docs/arquivo/ONDA16-FASE7-COLETA.md`).

Prezados,

Sou [nome completo], mestrando(a) em [programa], [instituição]. Estudo previsão de alagamento na Região Metropolitana do Recife e
uso, com citação da fonte, os dados abertos da APAC. Peço três esclarecimentos sobre o serviço público "meteorologia24h":

1. **Limiares do Rio Duas Unas** (estação 260790119H, Jaboatão Centro): os valores 200, 230 e 330 de pré-alerta, alerta e
   inundação estão em centímetros? Em relação a que referência (régua local, zero do sensor ou outro datum)? Existe ficha da
   estação com a cota do zero da régua?
2. **Fuso do campo `Data-hora`**: os horários estão na hora local de Pernambuco (UTC−3) ou em UTC?
3. **Histórico**: há série histórica desse serviço (nível e chuva a cada 10 min) disponível para download? Se houver, peço o
   endereço; não peço produção de dado novo.
4. **Radar** (acrescentado em 2026-11-23, onda 16, Fase 6.3): as imagens do radar da APAC publicadas no ESIG do Recife
   (`pgdbesig_esi2_MD_APAC_v2`, ImageServer, uma imagem a cada 10 min) são figuras coloridas. Existe a tabela de cores da
   legenda em dBZ (cor → refletividade), ou o produto em refletividade (dBZ) em formato de grade? Com ele seria possível
   converter para mm/h pela relação de Marshall–Palmer.

   Ampliado em 2026-12-01 (apresentação de 08/12): a leitura da imagem por cor, comparada com os pluviômetros do Cemaden de
   12 a 30/11/2026, acertou 0,06 contra o critério de 0,7, e a melhor separação ficou cerca de 3 km ao sul do pixel calculado
   (`projeto-mapi-ai/reports/radar/CONFERENCIA.md` e `DIAGNOSTICO.md`). Peço, só do que já existe:

   a. **Legenda oficial** da imagem CAPPI: o valor de cada cor em mm/h ou em dBZ, e a relação Z–R usada, se houver.
   b. **Geometria da imagem:** sistema de referência, extensão (cantos) e tamanho do pixel, e se o produto publicado é só o
      radar de Chã Grande ou um mosaico, com a altura do CAPPI.
   c. **Termo de uso:** se as imagens podem ser guardadas e citadas numa dissertação, e se figuras derivadas podem ser
      publicadas.
   d. **Histórico do CAPPI:** se há arquivo das imagens (ou da grade) anteriores a novembro de 2026 para download, e o endereço.
5. **Avisos meteorológicos** (acrescentado em 2026-12-05, onda 18): o histórico dos avisos emitidos pela APAC para a Região
   Metropolitana do Recife de 2021 até hoje (nível Observação, Atenção ou Alerta; data e hora de emissão e de validade;
   municípios), em CSV, se existir. Serve para medir quanto antes o aviso da véspera chegou nos dias de alagamento.

Os dados serão citados com a fonte na dissertação. Obrigado(a).

[nome] · [e-mail institucional]
