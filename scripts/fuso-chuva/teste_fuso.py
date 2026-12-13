"""Teste de fuso das fontes de chuva por correlação cruzada (pré-registro: docs/PRE-REGISTRO-FUSO-CHUVA.md).

Uso:
    python scripts/fuso-chuva/teste_fuso.py scripts/fuso-chuva/saida/eventos.csv

Só lê o banco (docker exec mapi-db psql ... COPY TO STDOUT). Não grava nada no banco.
Saídas em scripts/fuso-chuva/saida/: braco_a.csv (um par por evento), braco_b.csv (uma estação por linha) e o resumo no
terminal.

Convenção: A é a referência e B a fonte testada. r(L) = Pearson entre A(t) e B(t + L). L* > 0 quer dizer que o carimbo
de B vem L* minutos depois do de A para a mesma chuva.
"""
import io
import subprocess
import sys

import numpy as np
import pandas as pd

PASSO = pd.Timedelta(minutes=10)
LAGS = list(range(-240, 250, 10))                  # −4 h a +4 h, de 10 em 10 min
TETO_MM_H = 300.0                                  # variable_catalog.max_value (V55): taxa máxima por bloco
MIN_MM, MIN_PASSOS, MIN_R, MIN_PARES = 2.0, 3, 0.3, 12
MARGEM = pd.Timedelta(hours=3)                     # janela do evento: início − 3 h a fim + 3 h

# Braço A: decisório e controles (seção 3.2 do pré-registro)
PARES_A = [
    ("decisorio", ("CEMADEN_PED", "260345402A"), ("ANA_SOAP", "39187800")),     # Alberto Maia × São Lourenço da Mata II
    ("controle", ("CEMADEN_PED", "261160621A"), ("CEMADEN_PED", "261160609A")),  # Areias × Imbiribeira (2,68 km)
    ("controle", ("CEMADEN_PED", "260345402A"), ("CEMADEN_PED", "260345401A")),  # Alberto Maia × Timbi (1,29 km)
]
INI_B, FIM_B = pd.Timestamp("2026-11-08T00:00:00Z"), pd.Timestamp("2026-12-12T00:00:00Z")


def psql(sql):
    cmd = ["docker", "exec", "-i", "mapi-db", "psql", "-U", "mapi_user", "-d", "mapi_db", "-v", "ON_ERROR_STOP=1",
           "-c", f"COPY ({sql}) TO STDOUT WITH CSV HEADER"]
    out = subprocess.run(cmd, check=True, capture_output=True, text=True).stdout
    return pd.read_csv(io.StringIO(out))


def blocos(source, station, ini, fim):
    """Leituras de chuva da fonte, sem as que passam do teto físico (mesma regra da V55)."""
    df = psql(f"""
        SELECT ts_utc, COALESCE(interval_start_utc, ts_utc) AS ini_utc, value
        FROM observation_current
        WHERE source = '{source}' AND station_id = '{station}' AND variable = 'precipitation' AND value IS NOT NULL
          AND resolution <> 'PT1H' AND ts_utc > '{ini.isoformat()}' AND ts_utc <= '{fim.isoformat()}'
          AND value * 3600.0 / GREATEST(extract(epoch FROM ts_utc - COALESCE(interval_start_utc, ts_utc)), 600.0)
              <= {TETO_MM_H}""")
    for c in ("ts_utc", "ini_utc"):
        df[c] = pd.to_datetime(df[c], utc=True, format="ISO8601")
    return df


def serie10(df, ini, fim):
    """Grade de 10 min (fim do passo) de ini a fim. Bloco espalhado por igual em sub-passos de 5 min; bloco sem início
    (ou com início = fim) vale como bloco de 10 min. Passo que nenhum bloco cobre fica NaN (lacuna, não zero)."""
    grade = pd.date_range(ini + PASSO, fim, freq="10min")
    cinco = pd.Series(np.nan, index=pd.date_range(ini + pd.Timedelta(minutes=5), fim, freq="5min"))
    for ts, st, v in df[["ts_utc", "ini_utc", "value"]].itertuples(index=False):
        if st >= ts:
            st = ts - PASSO
        idx = cinco.index[(cinco.index > st) & (cinco.index <= ts)]
        if len(idx):
            cinco.loc[idx] = cinco.loc[idx].fillna(0) + v / len(idx)
    s10 = cinco.groupby(np.ceil((cinco.index - ini) / PASSO).astype(int)).agg(lambda x: x.sum() if x.notna().any() else np.nan)
    s10.index = [ini + k * PASSO for k in s10.index]
    return s10.reindex(grade)


def xcorr(a, b, janela):
    """r(L) para cada L, nos passos da janela em que A(t) e B(t + L) existem."""
    r = {}
    for lag in LAGS:
        bl = b.shift(-lag // 10)                       # bl(t) = b(t + lag)
        x, y = a.reindex(janela), bl.reindex(janela)
        ok = x.notna() & y.notna()
        if ok.sum() < MIN_PARES or x[ok].std() == 0 or y[ok].std() == 0:
            r[lag] = np.nan
        else:
            r[lag] = float(np.corrcoef(x[ok], y[ok])[0, 1])
    return pd.Series(r)


def pico(r):
    if r.notna().sum() == 0:
        return np.nan, np.nan
    m = r.max()
    cand = [lag for lag, v in r.items() if v == m]
    lag = min(cand, key=abs)                           # empate: menor |L|
    return lag, m


def avalia(a, b, janela):
    r = xcorr(a, b, janela)
    lag, rmax = pico(r)
    xa, xb = a.reindex(janela), b.reindex(janela)
    valido = (xa.sum() >= MIN_MM and xb.sum() >= MIN_MM and (xa > 0).sum() >= MIN_PASSOS
              and (xb > 0).sum() >= MIN_PASSOS and not np.isnan(rmax) and rmax >= MIN_R)
    return dict(mm_a=round(float(xa.sum()), 2), mm_b=round(float(xb.sum()), 2), passos_a=int((xa > 0).sum()),
                passos_b=int((xb > 0).sum()), lag_pico_min=lag, r_pico=None if np.isnan(rmax) else round(rmax, 3),
                r_lag0=None if np.isnan(r.get(0, np.nan)) else round(r[0], 3), valido=bool(valido))


def veredito(lags_validos, n_total, minimo_ok, minimo_desloc):
    """Regra das seções 3.5 e 4.4: inválido conta como não confirmado."""
    ok = sum(1 for lag in lags_validos if abs(lag) <= 20)
    for h in (-180, -120, -60, 60, 120, 180):
        perto = sum(1 for lag in lags_validos if abs(lag - h) <= 30)
        if perto >= minimo_desloc:
            return ok, f"DESLOCADO ({h // 60:+d} h em {perto} de {n_total})"
    return ok, "CONFIRMADO" if ok >= minimo_ok else "INCONCLUSIVO"


def braco_a(eventos):
    linhas = []
    for ev in eventos.itertuples():
        ini, fim = pd.Timestamp(ev.inicio), pd.Timestamp(ev.fim)
        janela = pd.date_range(ini - MARGEM + PASSO, fim + MARGEM, freq="10min")
        lo, hi = ini - MARGEM - pd.Timedelta(hours=4, minutes=10), fim + MARGEM + pd.Timedelta(hours=4, minutes=10)
        for papel, (sa, ea), (sb, eb) in PARES_A:
            a = serie10(blocos(sa, ea, lo, hi), lo, hi)
            b = serie10(blocos(sb, eb, lo, hi), lo, hi)
            linhas.append(dict(evento=ev.n, inicio=ev.inicio, papel=papel, a=f"{sa}:{ea}", b=f"{sb}:{eb}",
                               **avalia(a, b, janela)))
    return pd.DataFrame(linhas)


def braco_b():
    comuns = psql("""
        SELECT DISTINCT o.station_id FROM observation_current o
        WHERE o.source = 'CEMADEN' AND o.variable = 'precipitation'
          AND EXISTS (SELECT 1 FROM station p WHERE p.source = 'CEMADEN_PED' AND p.station_id = o.station_id)
        ORDER BY 1""").station_id.tolist()
    janela = pd.date_range(INI_B + PASSO, FIM_B, freq="10min")
    lo, hi = INI_B - pd.Timedelta(hours=4, minutes=10), FIM_B + pd.Timedelta(hours=4, minutes=10)
    linhas = []
    for est in comuns:
        a = serie10(blocos("CEMADEN_PED", est, lo, hi), lo, hi)
        b = serie10(blocos("CEMADEN", est, lo, hi), lo, hi)
        linhas.append(dict(estacao=est, a=f"CEMADEN_PED:{est}", b=f"CEMADEN:{est}", **avalia(a, b, janela)))
    return pd.DataFrame(linhas)


def main():
    eventos = pd.read_csv(sys.argv[1])
    saida = __import__("pathlib").Path(__file__).parent / "saida"
    a = braco_a(eventos)
    a.to_csv(saida / "braco_a.csv", index=False)
    for (papel, par_a, par_b), g in a.groupby(["papel", "a", "b"], sort=False):
        lags = g[g.valido].lag_pico_min.tolist()
        ok, v = veredito(lags, 20, 15, 10)
        print(f"Braço A {papel:<10} {par_a} × {par_b}: válidos {len(lags)}/20, |L*| ≤ 20 min em {ok}/20 → {v}")
    b = braco_b()
    b.to_csv(saida / "braco_b.csv", index=False)
    lags = b[b.valido].lag_pico_min.tolist()
    n = len(lags)
    if n < 8:
        print(f"Braço B: {n} estações válidas de {len(b)} (< 8) → INCONCLUSIVO")
    else:
        ok, v = veredito(lags, n, int(np.ceil(0.75 * n)), int(np.ceil(0.5 * n)))
        print(f"Braço B CEMADEN_PED × CEMADEN (mesma estação): válidas {n}/{len(b)}, |L*| ≤ 20 min em {ok}/{n} → {v}")


if __name__ == "__main__":
    main()
