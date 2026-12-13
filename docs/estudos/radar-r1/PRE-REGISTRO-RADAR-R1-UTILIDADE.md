# Pré-registro — radar da APAC, R1.5: o radar ajuda a ver a chuva dos pluviômetros?

- Status: **aprovado pelo Lucas em 2026-12-13**, com o critério da seção 5 como está. Fixado neste commit, antes de rodar.
- Data: 2026-12-13
- ADR: 0050 (revisão da trava do 0033)
- Antecedente: onda 16, negativo pela regra (e) (`projeto-mapi-ai/reports/radar/DIAGNOSTICO.md`): 72 blocos de 10 min em
  dois dias e acerto de 0,06 no pixel. No exploratório, com o máximo num raio de 3 px, o POD ficou em 0,46 a 0,51 e a razão
  de volume em 0,67 a 0,83. Este teste é **novo**:
  - tem mais dados;
  - usa a vizinhança 3 × 3 pedida no plano;
  - fixa o critério antes de rodar.

  O exploratório da onda 16 foi visto antes deste pré-registro e não conta como resultado.

## 1. Dados

- **Radar:** CAPPI 1 km gravadas (V33, `radar_image` com status `OK`), de **2026-11-12 18:25 UTC a 2026-12-14 00:00 UTC**.
- **Pluviômetros:** blocos da PED (`CEMADEN_PED`, `canonical_rain_block_v`) das estações a até 250 km do radar (-8,19;
  -35,464), no mesmo período.
  - Bloco de 10 min: vale como está.
  - Bloco seco (0 mm) de 20 a 60 min: vira 0 mm em cada um dos seus intervalos de 10 min. A PED só manda 10 min quando
    chove, e sem isso não haveria seco para medir o FAR.
  - Bloco molhado de mais de 10 min sai da conta, porque não há como saber os 10 min dele.
  - Leitura com nível SUSPEITA ou pior no QC da fase 4 sai, onde o QC cobre (50 km de Ibura, até 12/12).
- **Eventos:** sequências de intervalos de 10 min em que alguma estação tem ≥ 0,2 mm, separadas por 6 h sem nenhuma
  (ADR 0017). Entram todos os intervalos de 10 min de todas as estações dentro de cada evento, mais 1 h antes e 1 h depois.

## 2. Leitura do radar

- Imagem do intervalo (início, fim]: a de instante (minuto terminado em 5) dentro dele, com atraso 0. O diagnóstico da onda
  16 achou o melhor acerto em 0 min.
- Posição: a calculada (`campo.pixel_de`, orientação oeste a leste), **sem deslocamento**. Os da onda 16 não se repetiram.
- Classe pela cor exata (`legenda.py`, `legenda-apac-cappi-inferida-v2`):
  - transparente = 0 mm/h;
  - cinza 200,200,200 = classe à parte, contada mas sem valor;
  - outra cor = sem valor.
- Duas leituras, as duas relatadas:
  - **pixel**;
  - **3 × 3**: o máximo das classes com valor nos 9 pixels. O máximo, e não a média, porque são células de 1 a 2 km contra
    um pluviômetro pontual (achado da onda 16).
- Valor em mm/h = limite inferior da classe. Em mm por 10 min = mm/h × 10/60.
- **Máscaras:**
  - a da onda 16 (`campo.mascara_fixa`);
  - a dos dias secos (plano, R1.4): pixel com eco em mais de **20%** das imagens dos dias secos. Dia seco = nenhuma estação
    no alcance com ≥ 0,2 mm no dia (UTC). [20% é proposta minha, sem fonte]

  Pixel mascarado fica sem valor. Relato quantos pixels e quantos blocos cada máscara tira. O critério usa a máscara dos
  dias secos.

## 3. Medidas (por par estação × intervalo de 10 min)

- **Correlação de Spearman** entre a chuva do pluviômetro (mm em 10 min) e a do radar (3 × 3 e pixel).
- **"≥ 5 mm/h":** pluviômetro ≥ 0,833 mm em 10 min; radar com classe de limite inferior ≥ 5 mm/h (cor 85,156,0 ou acima).
  - POD = acertos / (acertos + perdidos);
  - FAR = falsos / (acertos + falsos).
- **Razão de volume:** radar ÷ pluviômetro, nos pares em que algum dos dois tem ≥ 0,2 mm.
- **IC 95%:** bootstrap por evento, com 1.000 reamostras e semente 42.
- Também por faixa de distância ao radar: até 100 km, de 100 a 175 km e de 175 a 250 km. O feixe sobe com a distância.

## 4. Amostra mínima

Se houver menos de **30 pares com pluviômetro ≥ 5 mm/h em pelo menos 5 eventos**, o resultado é **INCONCLUSIVO**, e
INCONCLUSIVO conta como não passar: o radar não entra na R2. [proposta minha, sem fonte]

## 5. Critério (aprovado pelo Lucas em 2026-12-13)

O radar **passa** se, na leitura 3 × 3, com a máscara dos dias secos, valerem as três condições:

1. Spearman ≥ 0,4, com o limite inferior do IC acima de 0;
2. POD ≥ 0,5 para "≥ 5 mm/h";
3. FAR ≤ 0,5 para "≥ 5 mm/h".

Os números 0,4 e 0,5 são propostas minhas, sem fonte. A ideia é que o radar acerte ao menos metade da chuva de 5 mm/h e
erre no máximo metade dos avisos. Se não passar, **paro** e o radar não entra nem na extrapolação (plano, R1.6).

## 6. O que não muda depois de ver

Período, estações, eventos, leitura, máscara do critério, limiares e critério. Qualquer mudança vira emenda datada, com o
motivo, e o resultado do texto original é relatado também.

## 7. Saída

`projeto-mapi-ai/reports/radar/utilidade_r1.json` e `docs/estudos/radar-r1/RESULTADO-RADAR-R1-UTILIDADE.md`. A rodada precisa do mapi-db e
do volume `radar-apac`, que estão no computador do Lucas.
