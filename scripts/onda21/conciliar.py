"""
Onda 21, fase 2 — conciliação: a tabela da rota (RainTableServiceImpl sobre a série do banco, sem o QC da onda 20;
com -Dconciliacao.banco=true o serviço lê o banco de verdade, só leitura)
contra a fase 0 (projeto-mapi-ai/analysis/chuva-acumulada, MAIS_PROXIMA com o QC da onda 20). Intervalo seco de 3 h,
mínimo de 0,2 mm, mesmo período (01/09/2021 a 16/11/2026 17:00 UTC). As próximas 4 h comparam a versão estrita (as 4
horas válidas), que é a da rota.

Uso: python scripts/onda21/conciliar.py <tabela_ibura_gap3.json> <pasta saida da fase 0> <csv de saída>
A diferença relativa acima de 5% sai marcada; cada uma precisa de explicação no documento de conciliação.
"""
import json
import sys
from pathlib import Path

import pandas as pd

CLS = {"SECO": "seco", "FRACA": "fraca", "MEDIA": "media", "FORTE": "forte"}


def rota(path):
    t = json.loads(Path(path).read_text())
    o = {}
    cob = t["cobertura"]
    o["cobertura|horas_validas"] = cob[0]["validHours"]
    o["cobertura|fracao_valida"] = cob[0]["validFraction"]
    o["cobertura|anos_validos"] = cob[0]["validYears"]
    for r in cob:
        o[f"cobertura|pct_{r['stationId']}"] = r["stationPct"]
    for r in t["classes"]:
        c = CLS[r["classe"]]
        for a, b in (("hoursPerYear", "horas_ano"), ("episodesPerYear", "episodios_ano"), ("durationMeanH", "duracao_media_h"),
                     ("durationCv", "duracao_cv"), ("mmHMean", "mm_h_medio"), ("mmHP90", "mm_h_p90")):
            o[f"classes|{c}_{b}"] = r[a]
    for r in t["transicoes"]:
        o[f"transicoes|{CLS[r['de']]}->{CLS[r['para']]}"] = r["probability"]
    for r in t["acumulado"]:
        x = int(r["xMm"])
        o[f"acumulado|X{x}_eventos_ano"] = r["eventsPerYear"]
        o[f"acumulado|X{x}_frac_chega_80"] = r["fractionReachY"]
        o[f"acumulado|X{x}_h_ate_80_mediana"] = r["hoursToYMedian"]
    anos = cob[0]["validYears"]
    o["regras|R60_movel_dias_ano"] = sum(r["daysWithR60Moving"] for r in t["dias"]) / anos
    for r in t["proximas4h"]:
        o[f"proximas4h|{r['band']}_horas_ano"] = r["hoursPerYear"]
        o[f"proximas4h|{r['band']}_p50"] = r["p50Mm"]
        o[f"proximas4h|{r['band']}_p90"] = r["p90Mm"]
    return o


def fase0(d):
    d = Path(d)
    o = {}
    meta = json.loads((d / "serie_hora.json").read_text())
    o["cobertura|horas_validas"] = meta["horas_validas"]
    o["cobertura|fracao_valida"] = meta["fracao_valida"]
    o["cobertura|anos_validos"] = meta["anos_validos"]
    for s, p in meta["estacao_pct"].items():
        o[f"cobertura|pct_{s}"] = p
    c = pd.read_csv(d / "classes.csv").set_index("classe")
    for cl in c.index:
        for col in ("horas_ano", "episodios_ano", "duracao_media_h", "duracao_cv", "mm_h_medio", "mm_h_p90"):
            o[f"classes|{cl}_{col}"] = c.loc[cl, col]
    for r in pd.read_csv(d / "transicoes.csv").itertuples():
        o[f"transicoes|{r.de}->{r.para}"] = r.probabilidade
    a = pd.read_csv(d / "acumulado_gap3.csv").set_index("x_mm")
    for x in a.index:
        o[f"acumulado|X{x}_eventos_ano"] = a.loc[x, "eventos_ano"]
        o[f"acumulado|X{x}_frac_chega_80"] = a.loc[x, "frac_chega_y"]
        o[f"acumulado|X{x}_h_ate_80_mediana"] = a.loc[x, "h_ate_y_mediana"]
    rg = pd.read_csv(d / "regras_gap3.csv").set_index("regra")
    o["regras|R60_movel_dias_ano"] = rg.loc["R60_movel", "dias_ano"]
    p = pd.read_csv(d / "proximas4h_gap3.csv").set_index("faixa_mm")
    for f in p.index:
        o[f"proximas4h|{f}_horas_ano"] = p.loc[f, "horas_estrito"] / meta["anos_validos"]   # versão estrita (onda 21)
        o[f"proximas4h|{f}_p50"] = p.loc[f, "p50_mm_estrito"]
        o[f"proximas4h|{f}_p90"] = p.loc[f, "p90_mm_estrito"]
    return o


def main(tabela, saida_fase0, out):
    r, f = rota(tabela), fase0(saida_fase0)
    linhas = []
    for k in sorted(set(r) | set(f), key=lambda s: (s.split("|")[0], s)):
        a, b = f.get(k), r.get(k)
        dif = None
        if a is not None and b is not None and pd.notna(a) and pd.notna(b):
            dif = (b - a) / a * 100 if a else (0.0 if abs(b) < 5e-4 else float("inf"))
        g, n = k.split("|")
        linhas.append({"grupo": g, "numero": n, "fase0_com_qc": a, "rota": b,
                       "dif_pct": None if dif is None else round(dif, 1),
                       "acima_5pct": dif is not None and abs(dif) > 5})
    t = pd.DataFrame(linhas)
    t.to_csv(out, index=False)
    with pd.option_context("display.width", 200, "display.max_rows", 300):
        print(t.to_string(index=False))
    print(f"\n{len(t)} números; {int(t.acima_5pct.sum())} acima de 5%")


if __name__ == "__main__":
    main(*sys.argv[1:4])
