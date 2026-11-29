"""Baixa do ESIG (EMLURB) a macrodrenagem do Recife inteiro: trechos, canais, rios e bacias (onda 16, Fase 13).

Uso (rede só aqui; o levantamento lê os arquivos salvos e não acessa a rede):

    python3 -I scripts/canais/baixa_canais_esig.py

Saída em docs/extratos/esig-drenagem/cidade/:
  - MA_c<camada>.geojson  (resposta bruta, páginas juntadas, SR 31985)
  - MANIFESTO.csv  (arquivo, camada, nome da camada, registros, páginas, SHA-256, URL, data/hora UTC)

Consulta: where=1=1, outSR=31985, outFields=*, f=geojson, paginada por resultOffset. Só biblioteca padrão.
"""
import csv
import datetime as dt
import hashlib
import json
import time
import urllib.parse
import urllib.request
from pathlib import Path

RAIZ = Path(__file__).resolve().parents[2]
SAIDA = RAIZ / "docs" / "extratos" / "esig-drenagem" / "cidade"
BASE = "https://esigportal2.recife.pe.gov.br/arcgis/rest/services/Emlurb/BASES_DRENAGEM_RECIFE_MA/MapServer"
CAMADAS = {0: "Início e Fim dos Trechos", 1: "Nome do Trecho", 2: "Canais", 3: "Rios e Riachos", 4: "Bacias dos Rios"}
PAGINA = 1000


def get(url: str) -> bytes:
    req = urllib.request.Request(url, headers={"User-Agent": "mapi-levantamento/1.0"})
    for tentativa in range(4):
        try:
            with urllib.request.urlopen(req, timeout=120) as r:
                return r.read()
        except Exception:  # noqa: BLE001
            if tentativa == 3:
                raise
            time.sleep(5 * (tentativa + 1))
    raise RuntimeError("inalcançável")


def baixa(camada: int) -> tuple[dict, int, list[str]]:
    feats, urls, offset, paginas = [], [], 0, 0
    while True:
        params = {"where": "1=1", "outFields": "*", "outSR": 31985, "f": "geojson", "resultOffset": offset,
                  "resultRecordCount": PAGINA, "orderByFields": "OBJECTID"}
        url = f"{BASE}/{camada}/query?" + urllib.parse.urlencode(params)
        d = json.loads(get(url))
        if "error" in d:
            raise RuntimeError(f"camada {camada}: {d['error']}")
        urls.append(url)
        paginas += 1
        feats += d.get("features", [])
        if not d.get("exceededTransferLimit") and not d.get("properties", {}).get("exceededTransferLimit"):
            break
        offset += PAGINA
    return {"type": "FeatureCollection", "features": feats}, paginas, urls


def main() -> None:
    SAIDA.mkdir(parents=True, exist_ok=True)
    linhas = []
    for c, nome in CAMADAS.items():
        fc, paginas, urls = baixa(c)
        dados = json.dumps(fc, ensure_ascii=False, sort_keys=True).encode("utf-8")
        arq = f"MA_c{c}.geojson"
        (SAIDA / arq).write_bytes(dados)
        linhas.append([arq, c, nome, len(fc["features"]), paginas, hashlib.sha256(dados).hexdigest(), urls[0],
                       dt.datetime.now(dt.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")])
        print(arq, len(fc["features"]), "registros")
    with (SAIDA / "MANIFESTO.csv").open("w", newline="", encoding="utf-8") as f:
        w = csv.writer(f)
        w.writerow(["arquivo", "camada", "nome", "registros", "paginas", "sha256", "url_primeira_pagina", "baixado_utc"])
        w.writerows(linhas)


if __name__ == "__main__":
    main()
