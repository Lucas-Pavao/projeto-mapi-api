"""
Onda 21, fase 3: causa das lacunas do feed ao vivo do Cemaden (source CEMADEN, via APAC).

Entrada: CSV de horas.sql (uma linha por hora e estação com leitura PED na hora). Pergunta: nas horas em que a PED
tem leitura, o feed ao vivo também tem? Separado por "api no ar" (houve ciclo do alerta na hora), por estação, por hora
do dia (local) e por dia. Para as horas recuperadas depois (leitura ao vivo gravada quando a api voltou), mede o atraso
entre o fim da hora e a primeira gravação: é a profundidade do que o endpoint da APAC ainda devolve.

Uso: python analise.py <horas.csv> [saida.json]
"""
import json
import sys

import pandas as pd


def main(path, out=None):
    d = pd.read_csv(path, parse_dates=["hora_fim_utc", "primeira_ingestao"])
    d["vivo"] = d.n_vivo > 0
    d["no_ar"] = d.api_no_ar.astype(str).str.lower().isin(["t", "true"])
    d["atraso_h"] = (d.primeira_ingestao - d.hora_fim_utc).dt.total_seconds() / 3600
    d["hora_local"] = d.hora_fim_utc.dt.tz_convert("America/Recife").dt.hour
    d["dia"] = d.hora_fim_utc.dt.tz_convert("America/Recife").dt.date.astype(str)
    r = {"horas_estacao_com_ped": int(len(d)), "frac_com_vivo": round(float(d.vivo.mean()), 4),
         "horas_distintas": int(d.hora_fim_utc.nunique()),
         "frac_horas_api_no_ar": round(float(d.drop_duplicates("hora_fim_utc").no_ar.mean()), 4)}
    g = d.groupby("no_ar").vivo.agg(["size", "mean"])
    r["por_api_no_ar"] = {str(k): {"horas_estacao": int(v["size"]), "frac_com_vivo": round(float(v["mean"]), 4)}
                          for k, v in g.iterrows()}
    rec = d[~d.no_ar & d.vivo]
    r["recuperadas_com_api_fora"] = {"horas_estacao": int(len(rec)),
                                     "atraso_h_p50": round(float(rec.atraso_h.median()), 2) if len(rec) else None,
                                     "atraso_h_max": round(float(rec.atraso_h.max()), 2) if len(rec) else None}
    no = d[d.no_ar]
    r["no_ar_por_estacao"] = (no.groupby("station_id").vivo.mean().round(4).sort_values().to_dict())
    r["no_ar_por_hora_local"] = no.groupby("hora_local").vivo.mean().round(4).to_dict()
    r["no_ar_sem_vivo_por_dia"] = (no[~no.vivo].groupby("dia").size().to_dict())
    # buracos com a api no ar: horas em que NENHUMA estação teve leitura ao vivo
    h = no.groupby("hora_fim_utc").vivo.any()
    r["no_ar_horas_sem_nenhuma_estacao_viva"] = {"horas": int((~h).sum()), "de": int(len(h)),
                                                 "exemplos": [str(x) for x in h[~h].index[:10]]}
    # chuva: o feed perde mais hora de chuva?
    d["chuva"] = d.mm_ped >= 0.2
    r["no_ar_frac_vivo_hora_chuva_vs_seca"] = no.groupby(d.chuva).vivo.mean().round(4).rename(
        {True: "chuva", False: "seca"}).to_dict()
    txt = json.dumps(r, indent=1, ensure_ascii=False, default=str)
    print(txt)
    if out:
        open(out, "w").write(txt + "\n")


if __name__ == "__main__":
    main(*sys.argv[1:])
