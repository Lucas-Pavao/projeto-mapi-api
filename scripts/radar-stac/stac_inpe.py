"""Quais radares do catálogo STAC do INPE (br-weather-radar-cappi-1) cobrem o Recife, e desde quando.

Uso (precisa de internet; data.inpe.br):
    pip install pystac-client
    python scripts/radar-stac/stac_inpe.py                         # janelas padrão
    python scripts/radar-stac/stac_inpe.py 2022-05-20/2022-06-05   # janela própria

Saída: uma tabela por janela com radar, instituição (owner), produtos e número de itens, e um CSV em
scripts/radar-stac/saida/stac_inpe_<data>.csv. Nada é baixado além dos metadados.
"""
import collections
import csv
import datetime as dt
import pathlib
import sys

import pystac_client

URL = "https://data.inpe.br/bdc/stac/v1/"
COLECAO = "br-weather-radar-cappi-1"
# Recife e ~150 km de mar a leste (lon -36,0 a -33,5; lat -9,5 a -6,5)
BBOX = [-36.0, -9.5, -33.5, -6.5]
# Evento extremo de maio/2022 e uma quadra chuvosa por ano (amostra de 15 dias para não varrer tudo)
JANELAS = [
    "2020-05-01/2020-05-15",
    "2021-05-01/2021-05-15",
    "2022-05-20/2022-06-05",
    "2023-05-01/2023-05-15",
    "2024-05-01/2024-05-15",
    "2025-05-01/2025-05-15",
    "2026-05-01/2026-05-15",
]


def consulta(cat, janela):
    cont = collections.Counter()
    primeiro, ultimo = {}, {}
    for it in cat.search(collections=[COLECAO], bbox=BBOX, datetime=janela).items():
        p = it.properties
        chave = (p.get("radar"), p.get("owner"), ",".join(sorted(it.assets)))
        cont[chave] += 1
        t = it.datetime
        if t is not None:
            primeiro[chave] = min(primeiro.get(chave, t), t)
            ultimo[chave] = max(ultimo.get(chave, t), t)
    return [dict(janela=janela, radar=r, owner=o, assets=a, itens=n,
                 primeiro=primeiro.get((r, o, a)), ultimo=ultimo.get((r, o, a)))
            for (r, o, a), n in sorted(cont.items())]


def main():
    janelas = sys.argv[1:] or JANELAS
    cat = pystac_client.Client.open(URL)
    linhas = []
    for j in janelas:
        res = consulta(cat, j)
        print(f"\n== {j}: {len(res)} radar(es)")
        for r in res:
            print(f"  {r['radar']:<20} {r['owner']:<12} itens={r['itens']:<6} {r['assets']}")
        if not res:
            print("  nenhum item no recorte")
        linhas += res
    out = pathlib.Path(__file__).parent / "saida" / f"stac_inpe_{dt.date.today():%Y%m%d}.csv"
    out.parent.mkdir(exist_ok=True)
    with out.open("w", newline="") as f:
        w = csv.DictWriter(f, fieldnames=["janela", "radar", "owner", "assets", "itens", "primeiro", "ultimo"])
        w.writeheader()
        w.writerows(linhas)
    print(f"\nCSV: {out}")


if __name__ == "__main__":
    main()
