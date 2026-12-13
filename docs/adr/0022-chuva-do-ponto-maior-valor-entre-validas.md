# 0022 — Chuva do ponto: maior valor entre as estações válidas, com checagem espacial mensal

- Status: substituído por 0037 (2026-11-30: o método padrão passou a `MAIS_PROXIMA`; o máximo continua calculado ao lado). Antes: aprovado (2026-11-09, Lucas: decisão 3 da etapa 2, regra por extenso)
- Data: 2026-11-09
- Decisores: Claude (autor), Lucas
- Tarefa: F6-DADOS-02
- Altera: ADR 0018 (só a escolha dentro do raio; o raio e a origem declarada continuam)

## Contexto

O ADR 0018 escolheu "a estação mais próxima dentro de 5 km". Em maio/2022 a mais próxima do Derby (Torreão, a 2,07 km) marcou 0,0 mm, enquanto as vizinhas marcaram cerca de 700 mm. Cavaleiro marcou 65 mm. Imbiribeira e Jaboatão Centro marcaram cerca de metade das vizinhas (`docs/extratos/cemaden-ped.md`). "A mais próxima" sozinha leva a estação quebrada para a série do ponto.

## Opções consideradas

### A — Mais próxima (ADR 0018)
Contra: herda a falha da estação, como no Derby.

### B — Mais próxima entre as aprovadas na checagem
A favor: uma estação por vez, sem viés de seleção. Contra: a chuva convectiva cai em núcleos de poucos km; a mais próxima aprovada pode estar fora do núcleo.

### C — Maior valor entre as aprovadas
A favor: é a política do sistema para a chuva atual; leitura conservadora para risco de alagamento. Contra: o máximo de várias estações tende a ser maior que a chuva de qualquer uma, então a contagem de eventos fortes sobe (o argumento do ADR 0018 contra o máximo). Uma estação que exagera domina a série; por isso o excesso também reprova na checagem.

### D — Média das aprovadas
Contra: suaviza o pico, o defeito da reanálise.

## Decisão

Opção C. Dentro do raio do vínculo (5 km), descartar as estações reprovadas na checagem espacial do mês e usar o maior valor horário entre as válidas; empate fica com a mais próxima. A opção B entra como sensibilidade no relatório.

**Checagem espacial** (`StationMonthChecker`), por estação e mês civil UTC. Compara a estação com cada vizinha a até 10 km nas horas em que as duas têm valor. A vizinha só conta se somar pelo menos 20 mm nessas horas.

| Defeito | Motivo | Critério |
|---|---|---|
| Cobertura parcial | `PARTIAL_COVERAGE` | nas horas com valor, blocos aceitos cobrem menos de 80% do tempo |
| Pluviômetro travado | `STUCK_ZERO` | mediana, entre as vizinhas, da soma da estação nas horas em comum abaixo de 1 mm |
| Entupimento | `UNDERCATCH` | mediana da razão estação/vizinha abaixo de 0,5 |
| Excesso | `OVERCATCH` | mediana da razão acima de 2,0 |

**Antes da checagem, pico isolado sai hora a hora** pela regra que o sistema já usa na chuva ao vivo (`RainSpatialCheck`): a hora de uma estação com 10 mm ou mais sai da série quando pelo menos 2 vizinhas a até 6 km informam a mesma hora abaixo de 1 mm. Cada hora retirada fica em `station_month_check.metrics.isolatedPeaksRemoved`. Sem isso, a seleção do maior valor levava à série do ponto um pico de uma estação só (255,5 mm/h com as vizinhas em 0,0), e a checagem mensal, que compara volumes, não enxerga uma hora.

Qualquer motivo reprova o mês (`FAIL`). Com menos de 2 vizinhas com chuva suficiente, a estação fica `UNCHECKED` e é usada, com o motivo `FEW_WET_NEIGHBORS`. Sem nenhuma hora com valor no mês, fica `OFFLINE`.

Por que cobertura de **bloco nas horas com valor**: na V22 o bloco que falta numa hora com leitura conta zero, então a estação que perde blocos tem a hora preenchida e volume baixo. Dia inteiro sem transmissão não reprova: já é lacuna e não distorce valor; a hora do ponto sai da vizinha válida.

**Revisão da regra (2026-11-09, `chuva-ponto-v1` → `chuva-ponto-v2`).** Na v1 a cobertura de bloco era sobre o mês inteiro. Em 5 anos ela reprovou 458 meses-estação por `PARTIAL_COVERAGE`; nesses meses os blocos cobriam 95–98% das horas com valor (exceto meses com menos de 20% de horas, 0,81), e o que derrubava a cobertura eram dias parados. Imbiribeira e Jaboatão Centro em maio/2022, apontados na etapa 1 como "metade das vizinhas", têm razão 0,92 e 0,87 nas horas em comum: o volume baixo era hora sem dado, não defeito de medição. As linhas da v1 ficam em `station_month_check` e `point_rain_hourly` como registro.

**`chuva-ponto-v3`** acrescenta o corte de pico isolado (151 horas-estação em 5 anos). **`chuva-ponto-v4`** é a v3 sobre a série sem a qualificação `0002` (ADR 0021). A v4 é a versão em uso pela tabela de eventos; a v3 fica como sensibilidade "com `0002`".

Todos os limiares são `[sem fonte]` como critério físico: escolhidos antes de olhar o rótulo de alagamento, gravados em cada linha de `station_month_check.metrics.rules` e sujeitos a sensibilidade.

**Três exigências**:

1. A checagem roda mês a mês (`station_month_check`, uma linha por estação e mês).
2. Cada hora da série do ponto (`point_rain_hourly`) declara a estação que forneceu o valor, a distância, quantas candidatas havia no raio, quantas estavam válidas e quantas tinham valor.
3. A estação reprovada não é apagada: a linha fica com status e motivos.

O vínculo estação↔ponto vai para `point_station_link` (`method = MAX_VALID`, `linkage_config` `MAX_VALID_MONTHLY`), com `valid_from`/`valid_to` = primeira e última hora com valor da estação nos dados (o cadastro não informa desativação).

## Consequências

- Melhor: estação quebrada sai do mês em que quebrou, com motivo; a série do ponto é auditável hora a hora.
- Pior: o máximo eleva o pico e a contagem de eventos fortes em relação a uma estação só; a comparação com a ANA e a reanálise (uma série por ponto) não é de mesma natureza. Por isso o relatório traz a opção B ao lado.
- Muda: a tabela de eventos ganha a fonte `CEMADEN_PED`, que lê `point_rain_hourly`; `stationId`/`stationDistanceM` do evento = estação da hora de pico; `rainOrigin = MEASURED_MAX_VALID`.

## Condições que reabririam a decisão

- Sensibilidade mostrar que o máximo muda a conclusão (eventos acima da capacidade) e a opção B não.
- Densidade de estações suficiente para interpolação com validação cruzada.
- Rótulo de alagamento com hora (hoje 0 dias com hora e ponto) permitir comparar as opções contra o desfecho.

## Nota de 2026-11-16 — a mesma regra na previsão ao vivo

A previsão ao vivo passou a montar a chuva com esta regra (ADR 0007, emenda 3), sobre a série canônica (PED, com a coleta ao vivo da mesma estação física nas horas que a PED ainda não tem). `point_rain_hourly` continua lendo só a PED e é refeita a cada hora (ADR 0021, emenda de 2026-11-16). O padrão de lacunas da série está em `docs/extratos/lacunas-chuva-ponto.md`.
