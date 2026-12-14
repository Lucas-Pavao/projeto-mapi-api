# 0051 — Regra de acumulado do evento (R-ACUM) como candidata na validação de 2027

- Status: aprovado em 14/12/2026 (merge do PR #124, ok do Lucas); X e k [fechar] com o Prof. Paulo
- Data: 2026-12-14
- Decisores: Claude (autor), Lucas
- Tarefa: Onda 21, Fase 4

## Contexto

- Ibura alaga pela chuva somada no evento, não pelo pico. Nos 5 dias de alagamento verificados, a R60 com janela móvel
  (≥ 25,15 mm em 60 min) liga em 2 (fonte: `projeto-mapi-ai/analysis/chuva-acumulada/saida/regras_gap3.csv`). Esses 5
  dias são conferência **circular**: o limiar de 80 mm da referência saiu deles.
- O rain_v2, que mirava o pico, não avisou nenhuma das 129 horas de ATENÇÃO do teste de 2026
  (`docs/estudos/rain-v2/VEREDITO-RAIN-V2.md`).
- A tabela de 5 anos da fase 0 dá a frequência de cada X sem olhar rótulo
  (`projeto-mapi-ai/analysis/chuva-acumulada/saida/curva_x.csv`). Com intervalo seco de 6 h, o acumulado do evento passa
  40 mm em 22,1 dias por ano, 60 mm em 13,2 e 80 mm em 9,6.
- O pré-registro da regra só de chuva (`docs/PRE-REGISTRO-REGRA-SO-CHUVA-2027.md`) tem só a R60 e a R-prev. Mudar o
  pré-registro antes do congelamento exige emenda datada.

## Opções consideradas

### A — Não registrar a R-ACUM; manter só a R60
A favor: nada muda; menos comparações. Contra: a validação mede só a hipótese do pico, que a fase 0 já mostra fraca em
Ibura (2 de 5, circular). Custo: zero.

### B — Registrar a R-ACUM com X escolhido pelos 5 dias de alagamento
Contra: X sairia do rótulo. Seria ajuste no conjunto de conferência, e qualquer POD medido depois ficaria inflado. Viola a
regra do prompt da onda 21 ("o catálogo nunca escolhe limiar").

### C — Registrar a R-ACUM com X fixado pela frequência (escolhida para a proposta)
X é o menor valor da curva "dias por ano × X" que liga em, no máximo, k × N_rel dias por ano. N_rel é a frequência de dias
com relato de alagamento em Ibura nas fontes da seção 3 da validação, contada só como número por ano, sem casar com chuva.
A favor: X não depende de quais dias alagaram. Contra: N_rel tem poucas fontes e pode ser subnotificado; k é escolha.
Custo: uma emenda e uma rota já pronta (PR api #122 e #123).

### D — Registrar R60 OU R-ACUM como uma candidata só
A favor: cobre os dois mecanismos. Contra: soma os falsos alarmes das duas; vira a regra de decisão B da emenda, como
alternativa, e não como candidata única.

## Decisão

Proposta: registrar a R-ACUM com X fixado pela frequência (opção C), na Emenda 2 datada de 14/12/2026. Ela entra na
validação dentro da candidata única "R60 ou R-ACUM", da opção D. Nada muda no ar.

Escolhas do Lucas de 14/12/2026:

- **Regra de decisão:** "R60 ou R-ACUM" como candidata única. Ela entra no lugar da R60 na seção 3 do pré-registro.
  Acertos e falsos alarmes de cada parte são relatados como descrição.
- **Medida:** a R-ACUM de 2027 é medida pelo pipeline da ia (com o QC da onda 20), depois do período, com o código da
  tag `validacao-2027-congelada`, a mesma da R60. O QC não é portado para o Java. A tela ao vivo usa a série da api, sem
  o QC: a diferença medida está na emenda 2, seção 2.
- **X e k (proposta, [fechar] com o Prof. Paulo):**
  - N_rel = 4,2 dias por ano, do CKAN a até 2 km de Ibura;
  - k = 2;
  - com G = 6 h, isso dá **X = 90 mm**, ou 8,2 dias por ano.

### Intervalo seco G = 6 h: justificativa física

- **O teste de 30% do ADR 0017 falhou.** A taxa de chegada de eventos cai 52% de 3 para 12 h, de 332,3 para 159,3 eventos
  por ano (ia `analysis/chuva-acumulada/saida/teste_adr0017.json`). Pela regra do ADR 0017, o intervalo precisa de
  justificativa física.
- **Justificativa (decisão do Lucas, 14/12/2026):** 6 h é da ordem do tempo de esvaziamento da galeria e do canal entre
  duas chuvas.
  - Chuva que volta antes disso cai sobre a rede ainda cheia e soma no mesmo evento.
  - Chuva que volta depois encontra a rede vazia.
  - No Ibura, o canal tem saída controlada pela maré. Meia maré semidiurna (M2, 12,42 h) dura cerca de 6,2 h, o que dá a
    mesma ordem de grandeza.
- **O tempo de esvaziamento medido** da galeria e do canal do Ibura continua [sem fonte]. Se aparecer um valor com fonte
  longe de 6 h, a decisão é reaberta (ver abaixo).
- **3 h e 12 h ficam como sensibilidade relatada, sem decidir.** Com 12 h, por exemplo, X = 40 mm liga 31,7 dias por ano,
  contra 22,0 com 6 h.

## Consequências

- Melhor: a validação passa a testar a hipótese do acumulado, com limiar que não vem do rótulo.
- Pior: mais uma comparação; com menos de 10 eventos, a validação já é "inconclusiva" e isso não muda.
- Precisa mudar: o código congelado precisa da rota de tabela (#122) e da composição ao vivo (#123), com o mesmo
  `RainTableCalculator`, para que o cálculo depois do período use a mesma lógica.
- Como medir: POD, FAR e CSI na janela (início − 6 h, início + 2 h), com IC de Clopper–Pearson, e a fração dos controles
  negativos (dias de 15 a 40 mm) em que a R-ACUM liga.

## Condições que reabririam a decisão

- N_rel não puder ser contado de nenhuma fonte da seção 3 antes do congelamento.
- Aparecer o tempo de esvaziamento da galeria e do canal do Ibura, com fonte, longe de 6 h.
- O Prof. Paulo não aceitar N_rel de 2 km ou k = 2; o X sai de novo da mesma curva.
- A conciliação da tabela com o banco (`docs/estudos/chuva-acumulada/CONCILIACAO-TABELA.md`, PR #122) mostrar
  diferença acima de 5% nos dias por ano da curva.
