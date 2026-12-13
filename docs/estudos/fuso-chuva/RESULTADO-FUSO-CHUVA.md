# Resultado — Teste de fuso das fontes de chuva

- Data: 2026-12-12. Pré-registro: `docs/estudos/fuso-chuva/PRE-REGISTRO-FUSO-CHUVA.md`, commit `a4a3b0d`, feito antes de rodar.
- Tarefa: Onda 20, fase 3. Script: `scripts/fuso-chuva/teste_fuso.py`. Saídas: `scripts/fuso-chuva/saida/braco_a.csv`
  e `braco_b.csv`.

## 1. Resultado pela regra pré-registrada

| Braço | Par | Válidos | Pico a até 20 min de zero | Veredito |
|---|---|---:|---:|---|
| B (decide o `CEMADEN` ao vivo) | mesma estação: PED × ao vivo | 21 de 28 | **21 de 21** | **CONFIRMADO** |
| A (decide a `ANA_SOAP`) | PED Alberto Maia × ANA São Lourenço da Mata II | 1 de 20 | 1 de 20 | **INCONCLUSIVO** |
| A, controle | PED Areias × PED Imbiribeira | 6 de 20 | 4 de 20 | inconclusivo |
| A, controle | PED Alberto Maia × PED Timbi | 1 de 20 | 1 de 20 | inconclusivo |

**Nenhuma fonte saiu deslocada.** Não há histórico a corrigir.

- **Braço B:** a marcação UTC−3 do feed ao vivo (PR #40) está certa no `ts_utc` gravado. Nas 21 estações válidas,
  L* = 0 e o r no pico vai de 0,826 a 0,994. Se o feed viesse em UTC e fosse tratado como UTC−3, o pico estaria em +3 h.
- **Braço A:** a `ANA_SOAP` continua sem teste de fuso por correlação. A regra conta inválido como não confirmado.
  O único evento válido (n° 9, 28/10/2026) deu L* = −10 min.

## 2. Por que o braço A não teve poder

A escolha do par está no pré-registro: a vizinha era "a PED mais próxima com dado em 2023–2026". Esse critério só
exigia uma leitura, e a estação escolhida quase não tem dado:

| Estação PED | 2023 | 2024 | 2025 | 2026 |
|---|---:|---:|---:|---:|
| 260345402A Alberto Maia (lado A do par decisório) | 52 leituras, 2,0 mm | 27, 6,5 mm | 382, 25,7 mm | 1.546, 54,5 mm |
| 260345401A Timbi | 11.556, 2.261,7 mm | 11.120, 1.556,3 mm | 2.738, 709,3 mm | 4.428, 595,0 mm |
| 261160621A Areias | 10.638, 2.162,4 mm | 8.233, 1.451,2 mm | **nenhuma** | 7.017, 1.339,4 mm |
| 261160609A Imbiribeira | 8.781, 677,9 mm | 6.601, 530,6 mm | 12.046, 1.846,2 mm | 7.721, 756,8 mm |

(fonte: `SELECT station_id, extract(year FROM ts_utc), count(*), sum(value), count(*) FILTER (WHERE value > 0) FROM
observation_current WHERE source = 'CEMADEN_PED' AND variable = 'precipitation' AND station_id IN (...) AND ts_utc >=
'2023-01-01' GROUP BY 1, 2`, `mapi_db`, 2026-12-12.)

- No par decisório, Alberto Maia tem 0,0 mm em 19 dos 20 eventos, inclusive nos eventos em que a ANA vizinha mediu de
  40 a 147 mm (eventos 1, 5, 8, 11, 13, 15, 17, 18 e 20).
- Nos controles, Imbiribeira fica com 0,0 mm em 8 eventos em que Areias, a 2,68 km, mediu de 15 a 159 mm. Areias não
  tem nenhuma leitura em 2025.

Isso é assunto do controle de qualidade da fase 4: estação calada, buraco de um ano e zeros com vizinha chovendo.

## 3. Achado fora do pré-registro: o feed ao vivo perde horas inteiras

No braço B, a chuva do feed ao vivo é cerca de metade da chuva da PED na mesma estação (por exemplo, 33,2 mm × 11,4 mm em
Areias). Isso não é diferença de valor, é falta de cobertura: nas horas que as duas fontes têm, as somas batem.

| Estação | Horas com PED | Horas com ao vivo também | PED, todas as horas (mm) | PED, horas com ao vivo (mm) | Ao vivo (mm) |
|---|---:|---:|---:|---:|---:|
| 260790101A Muribeca | 393 | 190 | 54,0 | 37,6 | 31,7 |
| 260960001A Águas Compridas | 806 | 443 | 34,6 | 15,8 | 15,6 |
| 261160610A Alto Mandu | 808 | 445 | 42,0 | 21,3 | 21,1 |
| 261160621A Areias | 811 | 445 | 33,2 | 11,4 | 11,4 |

(fonte: soma por hora de `observation_current`, `CEMADEN` × `CEMADEN_PED`, de 2026-11-08 a 2026-12-12, `mapi_db`.)

Cerca de 45% das horas não têm leitura ao vivo. Uma hipótese, sem teste: coletor parado com o computador suspenso ou
desligado (há registro de suspensão em 10/12 no PROGRESSO). Isso pesa no rain_v2: no ar, os olheiros vêm do feed ao
vivo. **Pendente:** medir as lacunas do feed ao vivo por hora do dia e cruzar com os ciclos do alerta. Não muda o
veredito do fuso.

## 4. O que fica pendente

- ~~ANA sem teste de fuso.~~ Refeito com ok do Lucas na seção 5: inconclusivo pela regra, sem sinal de erro de 1 a 3 h.
- O controle de qualidade da fase 4 deve pegar os casos da seção 2.

## 5. Teste novo da ANA, com o par escolhido por cobertura

Pré-registro: `docs/estudos/fuso-chuva/PRE-REGISTRO-FUSO-CHUVA-ANA.md`, commit `e920726`, feito antes de rodar. Saída:
`scripts/fuso-chuva/saida/braco_a2.csv`.

### 5.1 Pela regra pré-registrada

| Par | Distância e direção | Válidos | \|L*\| ≤ 20 min | Veredito |
|---|---|---:|---:|---|
| PED Jardim Primavera × **ANA São Lourenço da Mata II** | 6,2 km, a oeste-noroeste | 11 de 20 | 2 de 20 | **INCONCLUSIVO** |
| PED Jardim Primavera × PED Convento Carmelo (controle) | 1,2 km, a leste | 13 de 20 | 12 de 20 | inconclusivo |
| PED Jardim Primavera × PED Nova Descoberta (controle) | 7,8 km, a leste-nordeste | 12 de 20 | 8 de 20 | inconclusivo |

**A ANA não saiu deslocada.** Nenhum h ∈ {±1, ±2, ±3} h junta 10 eventos. O mais perto disso é +1 h, com 7 eventos na
faixa de +30 a +90 min, e todos eles estão entre +30 e +40 min.

### 5.2 O que os picos mostram (descritivo, fora da regra)

| Par | L* dos eventos válidos (min: eventos) | Mediana | r mediano no pico |
|---|---|---:|---:|
| × ANA (oeste) | +30: 6; +20: 2; +40: 1; +100: 1; −230: 1 | **+30** | 0,806 |
| × Convento Carmelo (1,2 km) | 0: 10; −10: 2; +30: 1 | 0 | 0,934 |
| × Nova Descoberta (leste) | −10: 4; −20: 3; outros 5, espalhados | **−15** | 0,814 |

(fonte: `braco_a2.csv`, só eventos válidos; a soma de cada linha é o número de válidos da seção 5.1.)

- **Leitura:** o sinal do atraso acompanha a direção. A estação a leste recebe a chuva antes (−15 min); a ANA, a oeste,
  recebe depois (+30 min); a estação a 1,2 km fica em 0. É o que se espera de chuva que entra do mar e anda para o
  interior. Um erro de relógio daria o mesmo atraso em todas as direções, e daria horas, não minutos.
- **A conta não fecha inteira.** Nova Descoberta fica 7,5 km a leste da referência (componente leste-oeste) e recebe a
  chuva 15 min antes, o que dá uns 30 km/h. A essa velocidade, a ANA, 5,7 km a oeste, deveria atrasar ≈ 11 min, mas
  atrasa 30. Sobram ≈ 20 min que o deslocamento da chuva não explica (fonte: coordenadas em `station`; medianas da
  tabela acima). É pouco para um erro de fuso, mas é mais que o passo de 15 min da ANA.
- **Conclusão prática:** os dados não mostram erro de fuso de 1 a 3 h na ANA, e não há histórico a corrigir. Também não
  confirmam a hora da ANA com precisão de 20 min.
- **Pendente:**
  - conferir na documentação da ANA se o carimbo do dado de 15 min é o fim do intervalo;
  - repetir a comparação com uma PED bem coberta a oeste da ANA, onde o atraso pela direção teria o sinal oposto.
- **Lição para o próximo pré-registro de fuso:** com 20 eventos e inválido contando como não confirmado, nem o controle
  a 1,2 km chega a 15 de 20 (12 de 20, com 7 inválidos). Um teste de fuso entre fontes diferentes precisa de par a
  menos de 2 km ou de uma correção pela direção do deslocamento da chuva, fixada antes.
