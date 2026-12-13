"""Quantos itens cada radar do STAC do INPE tem sobre Ibura e a leste, por ano, mês e dia (só metadados).

Uso (precisa de internet; data.inpe.br):
    pip install pystac-client
    python scripts/radar-stac/contagem_por_radar.py

Usa a contagem do servidor (numberMatched), sem listar os itens, exceto na amostra de horários de 2025-2026.
Saída: scripts/radar-stac/saida/contagem_por_radar_<data>.csv e, no terminal, o resumo por ano e por dia de nov-dez/2026.
"""
import calendar
import collections
import csv
import datetime as dt
import math
import pathlib
import warnings

import pystac_client

warnings.filterwarnings("ignore")  # o servidor só anuncia GET; o pystac-client avisa e segue
URL = "https://data.inpe.br/bdc/stac/v1/"
COLECAO = "br-weather-radar-cappi-1"
RADARES = ["maceio", "natal", "quixeramobim"]
dlon = lambda km: km / (111.32 * math.cos(math.radians(8.12)))
PONTOS = {"ibura": (-34.94, -8.12), "leste50": (-34.94 + dlon(50), -8.12), "leste100": (-34.94 + dlon(100), -8.12)}


def n(cat, geom, radar, ini, fim):
    return cat.search(collections=[COLECAO], intersects=geom, datetime=f"{ini}/{fim}",
                      query={"radar": {"eq": radar}}, max_items=1).matched()


def main():
    cat = pystac_client.Client.open(URL)
    linhas = []
    for nome, (lon, lat) in PONTOS.items():
        g = {"type": "Point", "coordinates": [lon, lat]}
        for radar in RADARES:
            for ano in range(2020, 2027):
                total = n(cat, g, radar, f"{ano}-01-01T00:00:00Z", f"{ano}-12-31T23:59:59Z")
                linhas.append((nome, round(lon, 4), radar, ano, "ano", "", total))
                print(nome, radar, ano, total)
                if total and nome == "ibura":
                    for m in range(1, 13):
                        ult = calendar.monthrange(ano, m)[1]
                        linhas.append((nome, round(lon, 4), radar, ano, f"{m:02d}", "",
                                       n(cat, g, radar, f"{ano}-{m:02d}-01T00:00:00Z", f"{ano}-{m:02d}-{ult}T23:59:59Z")))
    g = {"type": "Point", "coordinates": list(PONTOS["ibura"])}
    for radar in ["maceio", "natal"]:
        d = dt.date(2026, 11, 1)
        while d <= dt.date.today():
            linhas.append(("ibura", -34.94, radar, d.year, f"{d.month:02d}", f"{d.day:02d}",
                           n(cat, g, radar, f"{d}T00:00:00Z", f"{d}T23:59:59Z")))
            d += dt.timedelta(days=1)
    its = list(cat.search(collections=[COLECAO], intersects=g, datetime="2025-02-01T00:00:00Z/2026-05-31T23:59:59Z",
                          query={"radar": {"eq": "maceio"}}).items())
    print("maceio 2025-02..2026-05:", len(its), "itens; horários mais comuns:",
          collections.Counter(i.datetime.strftime("%H:%M") for i in its).most_common(5),
          "; ativos:", collections.Counter(",".join(sorted(i.assets)) for i in its).most_common())
    out = pathlib.Path(__file__).parent / "saida" / f"contagem_por_radar_{dt.date.today():%Y%m%d}.csv"
    out.parent.mkdir(exist_ok=True)
    with out.open("w", newline="") as f:
        w = csv.writer(f)
        w.writerow(["ponto", "lon", "radar", "ano", "mes", "dia", "itens"])
        w.writerows(linhas)
    print("CSV:", out)


if __name__ == "__main__":
    main()
