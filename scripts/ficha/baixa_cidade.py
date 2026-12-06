"""Baixa, para a ficha automática (onda 19, etapa 1), duas bases da cidade inteira:

1. bocas de lobo do ESIG (EMLURB, BASES_DRENAGEM_RECIFE_MI, camada 0, TIPO = 'BL'), SR 31985, paginadas;
2. vias de veículo do OpenStreetMap (Overpass, ODbL) no retângulo do mosaico do MDT (terreno/mosaico_gdalinfo.txt).

Uso (rede só aqui; a ficha lê os arquivos salvos):  python3 -I scripts/ficha/baixa_cidade.py
Saída: docs/extratos/ficha-cidade/{MI_c0_BL.geojson, vias_osm_mosaico.json.gz, MANIFESTO.csv}. Só biblioteca padrão.
"""
import csv
import gzip
import datetime as dt
import hashlib
import json
import time
import urllib.parse
import urllib.request
from pathlib import Path

RAIZ = Path(__file__).resolve().parents[2]
SAIDA = RAIZ / "docs" / "extratos" / "ficha-cidade"
MI = "https://esigportal2.recife.pe.gov.br/arcgis/rest/services/Emlurb/BASES_DRENAGEM_RECIFE_MI/MapServer/0/query"
OVERPASS = "https://overpass-api.de/api/interpreter"
# retângulo do mosaico (UTM 25S 276017–296878 E, 9096713–9124483 N) em graus, com folga
SUL, OESTE, NORTE, LESTE = -8.169, -35.032, -7.915, -34.843
VIAS = ("motorway|trunk|primary|secondary|tertiary|unclassified|residential|service|living_street|motorway_link|"
        "trunk_link|primary_link|secondary_link|tertiary_link|road")
UA = {"User-Agent": "mapi-levantamento/1.0"}


def get(url, data=None, timeout=300):
    req = urllib.request.Request(url, data=data, headers=UA)
    for t in range(4):
        try:
            with urllib.request.urlopen(req, timeout=timeout) as r:
                return r.read()
        except Exception:  # noqa: BLE001
            if t == 3:
                raise
            time.sleep(10 * (t + 1))


def baixa_bl():
    feats, offset, pags, url0 = [], 0, 0, None
    while True:
        p = {"where": "TIPO='BL'", "outFields": "OBJECTID,TIPO", "outSR": 31985, "f": "geojson",
             "resultOffset": offset, "resultRecordCount": 1000, "orderByFields": "OBJECTID"}
        url = MI + "?" + urllib.parse.urlencode(p)
        url0 = url0 or url
        d = json.loads(get(url))
        if "error" in d:
            raise RuntimeError(d["error"])
        pags += 1
        feats += d.get("features", [])
        if not d.get("exceededTransferLimit") and not d.get("properties", {}).get("exceededTransferLimit"):
            break
        offset += 1000
    return {"type": "FeatureCollection", "features": feats}, pags, url0


def baixa_vias():
    q = f'[out:json][timeout:600];way["highway"~"^({VIAS})$"]({SUL},{OESTE},{NORTE},{LESTE});out geom tags;'
    return get(OVERPASS, data=urllib.parse.urlencode({"data": q}).encode(), timeout=900), q


def main():
    SAIDA.mkdir(parents=True, exist_ok=True)
    agora = lambda: dt.datetime.now(dt.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")  # noqa: E731
    linhas = []
    fc, pags, url0 = baixa_bl()
    b = json.dumps(fc, ensure_ascii=False, sort_keys=True).encode()
    (SAIDA / "MI_c0_BL.geojson").write_bytes(b)
    linhas.append(["MI_c0_BL.geojson", len(fc["features"]), pags, hashlib.sha256(b).hexdigest(), url0, agora(),
                   "EMLURB/ESIG, BASES_DRENAGEM_RECIFE_MI camada 0, TIPO='BL'"])
    print("bocas de lobo:", len(fc["features"]))
    raw, q = baixa_vias()
    gz = gzip.compress(raw, compresslevel=9, mtime=0)
    (SAIDA / "vias_osm_mosaico.json.gz").write_bytes(gz)
    n = sum(1 for e in json.loads(raw)["elements"] if e.get("type") == "way")
    linhas.append(["vias_osm_mosaico.json.gz", n, 1, hashlib.sha256(gz).hexdigest(), OVERPASS + " data=" + q, agora(),
                   "OpenStreetMap (ODbL), via Overpass"])
    print("vias:", n)
    with (SAIDA / "MANIFESTO.csv").open("w", newline="", encoding="utf-8") as f:
        w = csv.writer(f)
        w.writerow(["arquivo", "registros", "paginas", "sha256", "consulta", "baixado_utc", "fonte"])
        w.writerows(linhas)


if __name__ == "__main__":
    main()
