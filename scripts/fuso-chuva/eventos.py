"""Escolhe os 20 eventos de chuva mais fortes em Ibura (2023-01-01 a 2026-10-31), só pela série MAIS_PROXIMA do ponto.

Uso: python scripts/fuso-chuva/eventos.py <serie10min_AV_RECIFE_IBURA.csv.gz> scripts/fuso-chuva/saida/eventos.csv

Regra (pré-registrada em docs/PRE-REGISTRO-FUSO-CHUVA.md):
- série: projeto-mapi-ai/data/chuva_ponto/MAIS_PROXIMA/serie10min_AV_RECIFE_IBURA.csv.gz (sha256 no pré-registro);
- episódio: passos com mm > 0; dois trechos de chuva separados por menos de 60 min (menos de 6 passos sem chuva ou vazios)
  formam um episódio só;
- pico: maior valor de 10 min entre os passos com long_block = 0 (bloco longo espalhado não conta); episódio sem passo
  assim fica fora;
- ordem: pico (desc), depois maior soma móvel de 60 min (desc), depois início (asc). Ficam os 20 primeiros.
"""
import sys
import pandas as pd

SERIE = sys.argv[1]
df = pd.read_csv(SERIE, parse_dates=["slot_end_utc"])
df = df[(df.slot_end_utc > "2023-01-01T00:00:00Z") & (df.slot_end_utc <= "2026-11-01T00:00:00Z")].reset_index(drop=True)
chuva = df.mm.fillna(0) > 0
eps, ini, ult = [], None, None
for i, c in enumerate(chuva):
    if not c:
        continue
    if ini is None:
        ini = ult = i
    elif i - ult - 1 < 6:
        ult = i
    else:
        eps.append((ini, ult)); ini = ult = i
if ini is not None:
    eps.append((ini, ult))
linhas = []
for a, b in eps:
    e = df.iloc[a:b + 1]
    ok = e[e.long_block == 0]
    if ok.empty or ok.mm.max() <= 0:
        continue
    k = ok.mm.idxmax()
    linhas.append(dict(inicio=df.slot_end_utc[a] - pd.Timedelta(minutes=10), fim=df.slot_end_utc[b],
                       pico_10min=ok.mm.max(), pico_em=df.slot_end_utc[k], estacao_pico=df.station[k],
                       km=round(df.station_km[k], 2), max_60min=e.mm.fillna(0).rolling(6, min_periods=1).sum().max(),
                       total=e.mm.fillna(0).sum()))
ev = pd.DataFrame(linhas).sort_values(["pico_10min", "max_60min", "inicio"], ascending=[False, False, True]).head(20)
ev.insert(0, "n", range(1, 21))
pd.set_option("display.width", 200)
print(f"episódios: {len(eps)}; com passo fora de bloco longo: {len(linhas)}")
print(ev.to_string(index=False))
ev.to_csv(sys.argv[2], index=False)
