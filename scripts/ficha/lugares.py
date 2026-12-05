"""Geocodifica os lugares de alagamento citados na imprensa (onda 19, etapa 3; docs/PRE-REGISTRO-SUSCETIBILIDADE.md, seção 1)
e sorteia os lugares de comparação na malha viária do OSM (seção 2). Só o LUGAR: nenhuma data, contagem ou intensidade.

Uso (rede só para o Nominatim, com cache gravado; rodar com o Python da ia, que tem pyproj):
    ../projeto-mapi-ai/.venv/bin/python scripts/ficha/lugares.py
Entradas: docs/extratos/lugares-alagamento/itens.csv; docs/extratos/ficha-cidade/{vias_osm_mosaico.json.gz, MI_c0_BL.geojson}.
Saídas em docs/extratos/lugares-alagamento/: nominatim_cache.json, geocodificacao.csv, lugares_positivos.csv,
lugares_comparacao.csv e, em tools/terreno/, lugares_etapa3.csv (a lista para a ficha).
"""
import csv
import difflib
import gzip
import json
import math
import time
import unicodedata
import urllib.parse
import urllib.request
from pathlib import Path

import numpy as np
from pyproj import Transformer

RAIZ = Path(__file__).resolve().parents[2]
D = RAIZ / "docs" / "extratos" / "lugares-alagamento"
FC = RAIZ / "docs" / "extratos" / "ficha-cidade"
VIAS_VEICULO = {"motorway", "trunk", "primary", "secondary", "tertiary", "unclassified", "residential", "service",
                "living_street", "motorway_link", "trunk_link", "primary_link", "secondary_link", "tertiary_link", "road"}
INCERTEZA = {"CRUZAMENTO": 30.0, "NUMERO": 60.0, "REFERENCIA": 150.0}
JUNTA_M = 150.0
MAX_PROJ_M = 300.0
SEMENTE = 20261205
GRADE_M = 2000.0
POR_POSITIVO, POR_CELULA = 10, 2
LONGE_DE_POSITIVO_M = 200.0
COBERTURA_BL_M = 500.0
VIEWBOX = "-35.02,-7.93,-34.85,-8.16"
FWD = Transformer.from_crs(4326, 31985, always_xy=True)
INV = Transformer.from_crs(31985, 4326, always_xy=True)
PREFIXOS = {"avenida", "av", "rua", "r", "estrada", "travessa", "engenheiro", "eng", "doutor", "dr", "governador", "gov",
            "marechal", "mal", "professor", "prof", "presidente", "vereador"}


def norm(s):
    t = "".join(c for c in unicodedata.normalize("NFKD", s or "") if not unicodedata.combining(c)).lower()
    toks = "".join(c if c.isalnum() else " " for c in t).split()
    return " ".join(x for x in toks if x not in PREFIXOS)


def mesmo_nome(a, b):
    na, nb = norm(a), norm(b)
    return bool(na) and (na == nb or difflib.SequenceMatcher(None, na, nb).ratio() >= 0.88)


def le_vias():
    vias = []
    for e in json.load(gzip.open(FC / "vias_osm_mosaico.json.gz", "rt", encoding="utf-8"))["elements"]:
        tg = e.get("tags", {})
        if e.get("type") != "way" or tg.get("highway") not in VIAS_VEICULO:
            continue
        xs, ys = FWD.transform([g["lon"] for g in e["geometry"]], [g["lat"] for g in e["geometry"]])
        vias.append({"nome": tg.get("name", ""), "xy": np.c_[xs, ys], "len": float(np.hypot(*np.diff(np.c_[xs, ys], axis=0).T).sum())})
    return vias


def projeta(x, y, linhas):
    """Ponto mais próximo de (x, y) sobre as polilinhas; (px, py, d)."""
    best = (None, None, math.inf)
    for xy in linhas:
        a, b = xy[:-1], xy[1:]
        d = b - a
        L2 = (d ** 2).sum(1)
        u = np.clip(((x - a[:, 0]) * d[:, 0] + (y - a[:, 1]) * d[:, 1]) / np.where(L2 > 0, L2, 1), 0, 1)
        p = a + u[:, None] * d
        dist = np.hypot(p[:, 0] - x, p[:, 1] - y)
        k = int(np.argmin(dist))
        if dist[k] < best[2]:
            best = (float(p[k, 0]), float(p[k, 1]), float(dist[k]))
    return best


def cruzamento(l1, l2):
    """Par de pontos mais próximos entre duas famílias de vias; devolve (x, y, distância entre elas)."""
    best = (None, None, math.inf)
    for xy in l2:
        for v in xy[:: max(1, len(xy) // 200)]:
            px, py, d = projeta(v[0], v[1], l1)
            if d < best[2]:
                best = (px, py, d)
    return best


def nominatim(cache, **params):
    chave = json.dumps(params, sort_keys=True, ensure_ascii=False)
    if chave not in cache:
        q = {"format": "jsonv2", "limit": 3, "countrycodes": "br", "viewbox": VIEWBOX, "bounded": 1, **params}
        req = urllib.request.Request("https://nominatim.openstreetmap.org/search?" + urllib.parse.urlencode(q),
                                     headers={"User-Agent": "mapi-levantamento/1.0"})
        with urllib.request.urlopen(req, timeout=60) as r:
            cache[chave] = json.loads(r.read())
        time.sleep(1.1)
    return cache[chave]


def endereco_osm(via, numero):
    els = []
    for f in sorted(D.glob("enderecos_osm_*.json")):
        els += json.load(open(f, encoding="utf-8"))["elements"]
    cand = []
    for e in els:
        t = e.get("tags", {})
        if not mesmo_nome(t.get("addr:street", ""), via) or not t.get("addr:housenumber", "").isdigit():
            continue
        lat, lon = (e["lat"], e["lon"]) if "lat" in e else (e["center"]["lat"], e["center"]["lon"])
        cand.append((abs(int(t["addr:housenumber"]) - int(numero)), lat, lon))
    cand.sort()
    return [{"lat": cand[0][1], "lon": cand[0][2]}] if cand and cand[0][0] <= 100 else []


def geocodifica(it, vias, cache):
    linhas = [v["xy"] for v in vias if mesmo_nome(v["nome"], it["via"])]
    if not linhas:
        return None, "VIA_NAO_ACHADA_NO_OSM"
    tp = it["motivo_ou_tipo"]
    if tp == "CRUZAMENTO":
        outra = [v["xy"] for v in vias if mesmo_nome(v["nome"], it["arg1"])]
        if not outra:
            return None, "VIA_CRUZADA_NAO_ACHADA"
        x, y, d = cruzamento(linhas, outra)
        return (x, y, INCERTEZA[tp] + d), None if d <= 30 else "VIAS_NAO_SE_CRUZAM"
    if tp in ("NUMERO", "TRECHO"):
        pts = []
        for n in [it["arg1"]] + ([it["arg2"]] if tp == "TRECHO" else []):
            r = nominatim(cache, street=f"{n} {it['via']}", city="Recife", state="Pernambuco")
            if not r:   # segunda tentativa: texto livre
                r = nominatim(cache, q=f"{it['via']}, {n}, Recife")
            if not r:   # terceira: endereços addr:housenumber do OSM (Overpass, enderecos_osm_*.json), número exato ou o
                r = endereco_osm(it["via"], n)   # mais próximo a <= 100 (como no alinhamento de 21/11)
            if not r:
                return None, "NUMERO_NAO_ACHADO"
            pts.append(FWD.transform(float(r[0]["lon"]), float(r[0]["lat"])))
        mx, my = float(np.mean([p[0] for p in pts])), float(np.mean([p[1] for p in pts]))
        x, y, d = projeta(mx, my, linhas)
        meio = math.hypot(pts[0][0] - pts[-1][0], pts[0][1] - pts[-1][1]) / 2
        return (x, y, INCERTEZA["NUMERO"] + meio), None if d <= MAX_PROJ_M else "LONGE_DA_VIA"
    r = nominatim(cache, q=it["arg1"])
    if not r:
        return None, "REFERENCIA_NAO_ACHADA"
    rx, ry = FWD.transform(float(r[0]["lon"]), float(r[0]["lat"]))
    x, y, d = projeta(rx, ry, linhas)
    return (x, y, INCERTEZA["REFERENCIA"]), None if d <= MAX_PROJ_M else "REFERENCIA_LONGE_DA_VIA"


def sorteia(positivos, vias, bls):
    rng = np.random.default_rng(SEMENTE)
    segs = []
    for v in vias:
        xy = v["xy"]
        for a, b in zip(xy[:-1], xy[1:]):
            segs.append((a[0], a[1], b[0], b[1]))
    S = np.asarray(segs)
    L = np.hypot(S[:, 2] - S[:, 0], S[:, 3] - S[:, 1])
    mid = (S[:, :2] + S[:, 2:]) / 2
    cel = np.floor(mid / GRADE_M).astype(np.int64)
    chave = cel[:, 0] * 100000 + cel[:, 1]
    # cobertura: alguma boca de lobo a <= 500 m do meio do segmento (aproximação por grade de 500 m)
    bk = set(map(tuple, np.floor(bls / COBERTURA_BL_M).astype(np.int64)))
    mb = np.floor(mid / COBERTURA_BL_M).astype(np.int64)
    cob = np.array([any((i + di, j + dj) in bk for di in (-1, 0, 1) for dj in (-1, 0, 1)) for i, j in mb])
    pos_xy = np.asarray([(p["x"], p["y"]) for p in positivos])
    pcel = np.floor(pos_xy / GRADE_M).astype(np.int64)
    npos = {}
    for i, j in pcel:
        npos[i * 100000 + j] = npos.get(i * 100000 + j, 0) + 1
    out = []
    for k in sorted(set(chave[cob].tolist())):
        n = POR_POSITIVO * npos[k] if k in npos else POR_CELULA
        m = cob & (chave == k)
        idx = np.flatnonzero(m)
        tirados = 0
        tentativas = 0
        while tirados < n and tentativas < 50 * n:
            tentativas += 1
            s = idx[rng.choice(len(idx), p=L[idx] / L[idx].sum())]
            u = rng.random()
            x, y = S[s, 0] + u * (S[s, 2] - S[s, 0]), S[s, 1] + u * (S[s, 3] - S[s, 1])
            if len(pos_xy) and np.hypot(pos_xy[:, 0] - x, pos_xy[:, 1] - y).min() <= LONGE_DE_POSITIVO_M:
                continue
            out.append((x, y, int(k)))
            tirados += 1
    return out


def main():
    cache_f = D / "nominatim_cache.json"
    cache = json.loads(cache_f.read_text()) if cache_f.exists() else {}
    vias = le_vias()
    itens = [r for r in csv.DictReader(open(D / "itens.csv", encoding="utf-8")) if r["decisao"] == "ENTRA"]
    geo = []
    try:
        for it in itens:
            r, motivo = geocodifica(it, vias, cache)
            g = {"id": it["id"], "via": it["via"], "tipo": it["motivo_ou_tipo"], "motivo_falha": motivo}
            if r and not motivo:
                lon, lat = INV.transform(r[0], r[1])
                g.update({"x": round(r[0], 1), "y": round(r[1], 1), "latitude": round(lat, 6), "longitude": round(lon, 6),
                          "incerteza_m": round(r[2], 0)})
            geo.append(g)
            print(g, flush=True)
    finally:
        cache_f.write_text(json.dumps(cache, ensure_ascii=False, indent=1, sort_keys=True))
    campos = ["id", "via", "tipo", "latitude", "longitude", "x", "y", "incerteza_m", "motivo_falha"]
    with open(D / "geocodificacao.csv", "w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, campos, extrasaction="ignore", lineterminator="\n"); w.writeheader(); w.writerows(geo)
    # junção: <= 150 m na mesma via
    ok = [g for g in geo if not g["motivo_falha"]]
    lugares = []
    for g in ok:
        for L in lugares:
            if mesmo_nome(L["via"], g["via"]) and math.hypot(L["x"] - g["x"], L["y"] - g["y"]) <= JUNTA_M:
                L["ids"].append(g["id"])
                break
        else:
            lugares.append({**g, "ids": [g["id"]]})
    with open(D / "lugares_positivos.csv", "w", newline="", encoding="utf-8") as f:
        w = csv.writer(f, lineterminator="\n")
        w.writerow(["slug", "latitude", "longitude", "incerteza_m", "via", "ids"])
        for L in lugares:
            w.writerow([f"POS_{L['id']}", L["latitude"], L["longitude"], L["incerteza_m"], L["via"], " ".join(L["ids"])])
    bls = np.asarray([f["geometry"]["coordinates"][:2] for f in json.load(open(FC / "MI_c0_BL.geojson"))["features"]])
    comp = sorteia(lugares, vias, bls)
    with open(D / "lugares_comparacao.csv", "w", newline="", encoding="utf-8") as f:
        w = csv.writer(f, lineterminator="\n")
        w.writerow(["slug", "latitude", "longitude", "celula"])
        for n, (x, y, k) in enumerate(comp):
            lon, lat = INV.transform(x, y)
            w.writerow([f"CMP_{n:04d}", round(lat, 6), round(lon, 6), k])
    with open(RAIZ / "tools" / "terreno" / "lugares_etapa3.csv", "w", newline="", encoding="utf-8") as f:
        w = csv.writer(f, lineterminator="\n")
        w.writerow(["slug", "latitude", "longitude"])
        for L in lugares:
            w.writerow([f"POS_{L['id']}", L["latitude"], L["longitude"]])
        for n, (x, y, k) in enumerate(comp):
            lon, lat = INV.transform(x, y)
            w.writerow([f"CMP_{n:04d}", round(lat, 6), round(lon, 6)])
    print("positivos:", len(lugares), "de", len(ok), "geocodificados de", len(itens), "| comparação:", len(comp))


if __name__ == "__main__":
    main()
