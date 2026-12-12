"""Teste de fuso da ANA, com o par escolhido por cobertura (pré-registro: docs/PRE-REGISTRO-FUSO-CHUVA-ANA.md).

Uso:
    python scripts/fuso-chuva/teste_fuso_ana.py eventos   # escolhe os 20 eventos na estação de referência (antes do commit)
    python scripts/fuso-chuva/teste_fuso_ana.py teste     # roda a correlação (depois do commit do pré-registro)

Reaproveita as funções de teste_fuso.py (mesma série de 10 min, mesma correlação, mesma validade, mesma regra).
Só lê o banco. Saídas em scripts/fuso-chuva/saida/: eventos_ana.csv e braco_a2.csv.
"""
import pathlib
import sys

import numpy as np
import pandas as pd

sys.path.insert(0, str(pathlib.Path(__file__).parent))
import teste_fuso as tf  # noqa: E402

REF = ("CEMADEN_PED", "260345404A")                 # Jardim Primavera: 6,2 km da ANA, 94,5% de cobertura em 2023–2026
PARES = [
    ("decisorio", REF, ("ANA_SOAP", "39187800")),     # × São Lourenço da Mata II
    ("controle", REF, ("CEMADEN_PED", "260345401G")), # × Convento Carmelo, 1,16 km, 98,3%
    ("controle", REF, ("CEMADEN_PED", "261160605A")), # × Nova Descoberta, 7,83 km, 89,9%
]
INI, FIM = pd.Timestamp("2023-01-01T00:00:00Z"), pd.Timestamp("2026-11-01T00:00:00Z")
SAIDA = pathlib.Path(__file__).parent / "saida"


def eventos():
    """Mesma regra de eventos.py, aplicada à série da estação de referência: episódios separados por 60 min sem
    chuva; pico só entre passos cobertos por bloco de até 10 min; ordem por pico, soma de 60 min e início."""
    b = tf.blocos(*REF, INI, FIM)
    s = tf.serie10(b, INI, FIM)
    curto = pd.Series(False, index=s.index)
    for ts, st, _ in b[["ts_utc", "ini_utc", "value"]].itertuples(index=False):
        if (ts - st) <= tf.PASSO and ts in curto.index:
            curto[ts] = True
    chuva = s.fillna(0) > 0
    idx = np.flatnonzero(chuva.values)
    eps, ini = [], None
    for k, i in enumerate(idx):
        if ini is None:
            ini = ult = i
        elif i - ult - 1 < 6:
            ult = i
        else:
            eps.append((ini, ult)); ini = ult = i
    if ini is not None:
        eps.append((ini, ult))
    linhas = []
    for a, z in eps:
        e = s.iloc[a:z + 1]
        ok = e[curto.iloc[a:z + 1].values]
        if ok.empty or ok.max() <= 0:
            continue
        linhas.append(dict(inicio=e.index[0] - tf.PASSO, fim=e.index[-1], pico_10min=ok.max(), pico_em=ok.idxmax(),
                           max_60min=e.fillna(0).rolling(6, min_periods=1).sum().max(), total=e.fillna(0).sum()))
    ev = pd.DataFrame(linhas).sort_values(["pico_10min", "max_60min", "inicio"], ascending=[False, False, True]).head(20)
    ev.insert(0, "n", range(1, len(ev) + 1))
    ev.to_csv(SAIDA / "eventos_ana.csv", index=False)
    print(f"episódios: {len(eps)}; com passo de bloco curto: {len(linhas)}")
    print(ev.to_string(index=False))


def teste():
    ev = pd.read_csv(SAIDA / "eventos_ana.csv")
    linhas = []
    for e in ev.itertuples():
        ini, fim = pd.Timestamp(e.inicio), pd.Timestamp(e.fim)
        janela = pd.date_range(ini - tf.MARGEM + tf.PASSO, fim + tf.MARGEM, freq="10min")
        lo, hi = ini - tf.MARGEM - pd.Timedelta(hours=4, minutes=10), fim + tf.MARGEM + pd.Timedelta(hours=4, minutes=10)
        for papel, (sa, ea), (sb, eb) in PARES:
            a = tf.serie10(tf.blocos(sa, ea, lo, hi), lo, hi)
            b = tf.serie10(tf.blocos(sb, eb, lo, hi), lo, hi)
            linhas.append(dict(evento=e.n, inicio=e.inicio, papel=papel, a=f"{sa}:{ea}", b=f"{sb}:{eb}",
                               **tf.avalia(a, b, janela)))
    df = pd.DataFrame(linhas)
    df.to_csv(SAIDA / "braco_a2.csv", index=False)
    for (papel, pa, pb), g in df.groupby(["papel", "a", "b"], sort=False):
        lags = g[g.valido].lag_pico_min.tolist()
        ok, v = tf.veredito(lags, 20, 15, 10)
        print(f"Braço A2 {papel:<10} {pa} × {pb}: válidos {len(lags)}/20, |L*| ≤ 20 min em {ok}/20 → {v}")


if __name__ == "__main__":
    {"eventos": eventos, "teste": teste}[sys.argv[1]]()
