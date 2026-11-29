#!/usr/bin/env python3
"""MAPi — levantamento dos canais do Recife sobre o MDT do PE3D (onda 16, Fase 13). Roda dentro do container GDAL (run.sh,
etapa canais). Só GDAL/OGR + numpy + stdlib; determinístico.

Entradas (montagens): /terreno/mosaico.vrt e /terreno/ponto_terreno.csv; /tools/terreno/pontos_criticos.csv;
/esig/MA_c1.geojson (trechos), MA_c2.geojson (canais), MA_c3.geojson (rios), baixados por
scripts/canais/baixa_canais_esig.py (SR 31985).

Saídas em /terreno/canais/:
  canais_trechos.csv  um por trecho: cadastro + leito e margem no MDT, ao longo do eixo a cada 5 m
  canais_pontos.csv   um por ponto crítico e canal/rio a até 1 km: distância, leito e margem na aproximação, cota da rua
  canais_meta.json    parâmetros, hashes das entradas, referência vertical e maré usadas

Leitura do MDT sobre canal (declarada): o MDT é terreno nu do voo de 2016; sobre água o LiDAR devolve a superfície da
água no dia do voo (ou interpolação). "leito" aqui é a menor cota a até meia largura do eixo, não o fundo dragado.
Cotas no NR só pelo Δ do ADR 0009 (emenda 1): cota_NR = cota_MDT + 0,821 m.
"""
import csv, hashlib, json, math, os
import numpy as np
from osgeo import gdal, ogr, osr

gdal.UseExceptions()
OUT = "/terreno"
TOOLS = "/tools/terreno"
ESIG = "/esig"
VRT = f"{OUT}/mosaico.vrt"
ND = -9999.0
DELTA_NR_M = 0.821                     # ADR 0009, emenda 1 (RN 2603F)
# Maré do Porto do Recife em 2026 (tábua DHN no banco: tide_tables id 1, hour_data, 704 extremos; consulta de 2026-11-29)
MARE_NR = {"min_m": 0.04, "mediana_m": 1.30, "max_m": 2.59, "nivel_medio_m": 1.28}
PARAMS = dict(
    passo_eixo_m=5.0,
    largura_padrao_m=2.0,              # trecho sem LARGURA no cadastro
    leito="menor cota a <= max(1 m, largura/2) do ponto do eixo",
    margem="mediana das cotas no anel [largura/2 + 1 m, largura/2 + 5 m] do ponto do eixo",
    raio_aproximacao_m=25.0,           # amostras do eixo a <= 25 m do ponto mais próximo do canal
    raio_busca_ponto_m=1000.0,
    referencia_vertical=f"cota_NR = cota_MDT + {DELTA_NR_M} m (ADR 0009, emenda 1)",
    mare_nr_2026=MARE_NR,
)


def sha256(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for b in iter(lambda: f.read(1 << 20), b""):
            h.update(b)
    return h.hexdigest()


def srs(epsg):
    s = osr.SpatialReference(); s.ImportFromEPSG(epsg); s.SetAxisMappingStrategy(osr.OAMS_TRADITIONAL_GIS_ORDER)
    return s


def le_geojson(nome):
    with open(f"{ESIG}/{nome}", encoding="utf-8") as f:
        return json.load(f)["features"]


def linhas(geom):
    if geom["type"] == "LineString":
        return [geom["coordinates"]]
    if geom["type"] == "MultiLineString":
        return geom["coordinates"]
    return []


def amostra_eixo(coords, passo):
    """Pontos a cada `passo` metros ao longo da polilinha (inclui o primeiro e o último vértice)."""
    pts = []
    for (x0, y0, *_), (x1, y1, *_) in zip(coords[:-1], coords[1:]):
        seg = math.hypot(x1 - x0, y1 - y0)
        n = max(1, int(seg // passo))
        for k in range(n):
            t = k / n
            pts.append((x0 + t * (x1 - x0), y0 + t * (y1 - y0)))
    pts.append(tuple(coords[-1][:2]))
    return pts


class Mdt:
    def __init__(self):
        self.ds = gdal.Open(VRT)
        self.b = self.ds.GetRasterBand(1)
        self.gt = self.ds.GetGeoTransform()
        self.W, self.H = self.ds.RasterXSize, self.ds.RasterYSize

    def janela(self, xmin, ymin, xmax, ymax):
        gt = self.gt
        c0 = max(0, int(math.floor((xmin - gt[0]) / gt[1]))); c1 = min(self.W, int(math.ceil((xmax - gt[0]) / gt[1])))
        r0 = max(0, int(math.floor((ymax - gt[3]) / gt[5]))); r1 = min(self.H, int(math.ceil((ymin - gt[3]) / gt[5])))
        if c1 <= c0 or r1 <= r0:
            return None
        a = self.b.ReadAsArray(c0, r0, c1 - c0, r1 - r0).astype(np.float64)
        a[a == ND] = np.nan
        return a, gt[0] + c0 * gt[1], gt[3] + r0 * gt[5], gt[1], gt[5]


def perfil(mdt, coords, largura):
    """Leito e margem por amostra do eixo. Devolve lista de (x, y, leito, margem)."""
    w = largura if largura and largura > 0 else PARAMS["largura_padrao_m"]
    r_leito = max(1.0, w / 2.0); r_in, r_out = w / 2.0 + 1.0, w / 2.0 + 5.0
    xs = [c[0] for c in coords]; ys = [c[1] for c in coords]
    j = mdt.janela(min(xs) - r_out - 2, min(ys) - r_out - 2, max(xs) + r_out + 2, max(ys) + r_out + 2)
    out = []
    if j is None:
        return out
    a, x0, y0, dx, dy = j
    ny, nx = a.shape
    cx = x0 + (np.arange(nx) + 0.5) * dx
    cy = y0 + (np.arange(ny) + 0.5) * dy
    for (x, y) in amostra_eixo(coords, PARAMS["passo_eixo_m"]):
        ci = np.flatnonzero(np.abs(cx - x) <= r_out); ri = np.flatnonzero(np.abs(cy - y) <= r_out)
        if ci.size == 0 or ri.size == 0:
            continue
        sub = a[ri[0]:ri[-1] + 1, ci[0]:ci[-1] + 1]
        d = np.hypot(cx[ci][None, :] - x, cy[ri][:, None] - y)
        le = sub[(d <= r_leito) & ~np.isnan(sub)]
        mg = sub[(d >= r_in) & (d <= r_out) & ~np.isnan(sub)]
        out.append((x, y, float(le.min()) if le.size else float("nan"), float(np.median(mg)) if mg.size else float("nan")))
    return out


def nanmed(v):
    v = [x for x in v if not math.isnan(x)]
    return round(float(np.median(v)), 3) if v else ""


def nanq(v, q):
    v = [x for x in v if not math.isnan(x)]
    return round(float(np.quantile(v, q)), 3) if v else ""


def flag(obs, *palavras):
    o = (obs or "").lower()
    return int(any(p in o for p in palavras))


def main():
    os.makedirs(f"{OUT}/canais", exist_ok=True)
    mdt = Mdt()
    trechos, canais, rios = le_geojson("MA_c1.geojson"), le_geojson("MA_c2.geojson"), le_geojson("MA_c3.geojson")
    canal_por_cod = {f["properties"].get("CODIGO"): f["properties"] for f in canais}

    linhas_tr, perfis = [], {}
    for f in trechos:
        p = f["properties"]
        amostras = []
        for coords in linhas(f["geometry"]):
            amostras += perfil(mdt, coords, p.get("LARGURA"))
        perfis[p["OBJECTID"]] = amostras
        le = [s[2] for s in amostras]; mg = [s[3] for s in amostras]
        c = canal_por_cod.get(p.get("COD_CAD_CANAL"), {})
        leito_min = nanq(le, 0.0)
        linhas_tr.append({
            "objectid": p["OBJECTID"], "canal": p.get("NOME"), "trecho": p.get("TRECHO"), "bacia": p.get("BACIA"),
            "codigo_canal": p.get("COD_CAD_CANAL"), "comprimento_m": round(p.get("VLCOMPRIM") or 0, 1),
            "classificacao": p.get("CLASSIFICACAO"), "revestimento": p.get("TIPO_REVESTIMENTO"), "secao": p.get("TIPO_SECAO"),
            "largura_m": p.get("LARGURA"), "profundidade_cadastro_m": p.get("PROFUNDIDADE"),
            "conservacao": p.get("ESTADO_CONSERVACAO"), "limpeza": p.get("TIPO_LIMPEZA"),
            "vazao_canal_m3s": c.get("VAZAO"), "declividade_canal": c.get("DECLIVIDADE"),
            "amostras": len(amostras), "leito_mdt_min_m": leito_min, "leito_mdt_p50_m": nanmed(le),
            "margem_mdt_p50_m": nanmed(mg),
            "prof_mdt_p50_m": round(nanmed(mg) - nanmed(le), 3) if amostras and nanmed(mg) != "" and nanmed(le) != "" else "",
            "leito_nr_min_m": round(leito_min + DELTA_NR_M, 3) if leito_min != "" else "",
            "preamar_max_alcanca_leito": int(leito_min != "" and leito_min + DELTA_NR_M < MARE_NR["max_m"]),
            "nivel_medio_alcanca_leito": int(leito_min != "" and leito_min + DELTA_NR_M < MARE_NR["nivel_medio_m"]),
            "obs_inundacao": flag(p.get("OBSERVACOES"), "inunda"), "obs_assoreado": flag(p.get("OBSERVACOES"), "assore"),
            "obs_comporta": flag(p.get("OBSERVACOES"), "comporta"), "obs_bomba": flag(p.get("OBSERVACOES"), "bomba", "elevat"),
            "obs_lixo": flag(p.get("OBSERVACOES"), "lixo"), "obs_coberto": int(p.get("CLASSIFICACAO") == "Coberto"
                                                                            or flag(p.get("OBSERVACOES"), "cobert")),
            "observacoes": (p.get("OBSERVACOES") or "").replace("\n", " "),
        })
    cols = list(linhas_tr[0].keys())
    with open(f"{OUT}/canais/canais_trechos.csv", "w", newline="", encoding="utf-8") as fo:
        w = csv.DictWriter(fo, fieldnames=cols); w.writeheader(); w.writerows(linhas_tr)

    # pontos críticos
    with open(f"{TOOLS}/pontos_criticos.csv", encoding="utf-8") as f:
        pts = list(csv.DictReader(f))
    cota = {}
    with open(f"{OUT}/ponto_terreno.csv", encoding="utf-8") as f:
        for r in csv.DictReader(f):
            cota[r["slug"]] = float(r["cota_rua_m_raio5m"])
    tr = osr.CoordinateTransformation(srs(4326), srs(31985))
    tr_por_id = {f["properties"]["OBJECTID"]: f for f in trechos}
    saida = []
    for p in pts:
        x, y, _ = tr.TransformPoint(float(p["longitude"]), float(p["latitude"]))
        P = ogr.Geometry(ogr.wkbPoint); P.AddPoint_2D(x, y)
        rua = cota.get(p["slug"])
        achados = []
        for f in trechos:
            g = ogr.CreateGeometryFromJson(json.dumps(f["geometry"]))
            d = g.Distance(P)
            if d <= PARAMS["raio_busca_ponto_m"]:
                achados.append((d, "canal", f))
        for f in rios:
            g = ogr.CreateGeometryFromJson(json.dumps(f["geometry"]))
            d = g.Distance(P)
            if d <= PARAMS["raio_busca_ponto_m"]:
                achados.append((d, "rio", f))
        achados.sort(key=lambda t: t[0])
        vistos = set()
        for d, tipo, f in achados:
            pr = f["properties"]; chave = (tipo, pr.get("NOME"))
            if chave in vistos:
                continue
            vistos.add(chave)
            linha = {"slug": p["slug"], "tipo": tipo, "nome": pr.get("NOME"), "trecho": pr.get("TRECHO", ""),
                     "distancia_m": round(d, 1), "cota_rua_mdt_m": rua, "cota_rua_nr_m": round(rua + DELTA_NR_M, 3) if rua is not None else "",
                     "rua_abaixo_da_preamar_max": int(rua is not None and rua + DELTA_NR_M < MARE_NR["max_m"]),
                     "leito_aprox_mdt_m": "", "margem_aprox_mdt_m": "", "rua_menos_margem_m": "", "leito_aprox_nr_m": "",
                     "preamar_max_alcanca_leito": "", "largura_m": pr.get("LARGURA", ""), "conservacao": pr.get("ESTADO_CONSERVACAO", ""),
                     "vazao_canal_m3s": canal_por_cod.get(pr.get("COD_CAD_CANAL"), {}).get("VAZAO", "") if tipo == "canal" else "",
                     "observacoes": (pr.get("OBSERVACOES") or "").replace("\n", " ")}
            if tipo == "canal":
                g = ogr.CreateGeometryFromJson(json.dumps(f["geometry"]))
                # ponto do eixo mais próximo: entre as amostras do perfil, as a <= raio_aproximacao da mais próxima
                am = perfis.get(pr["OBJECTID"], [])
                if am:
                    dd = [math.hypot(s[0] - x, s[1] - y) for s in am]
                    k = int(np.argmin(dd)); x0, y0 = am[k][0], am[k][1]
                    perto = [s for s in am if math.hypot(s[0] - x0, s[1] - y0) <= PARAMS["raio_aproximacao_m"]]
                    le = nanq([s[2] for s in perto], 0.0); mg = nanmed([s[3] for s in perto])
                    linha["leito_aprox_mdt_m"], linha["margem_aprox_mdt_m"] = le, mg
                    if mg != "" and rua is not None:
                        linha["rua_menos_margem_m"] = round(rua - mg, 3)
                    if le != "":
                        linha["leito_aprox_nr_m"] = round(le + DELTA_NR_M, 3)
                        linha["preamar_max_alcanca_leito"] = int(le + DELTA_NR_M < MARE_NR["max_m"])
            saida.append(linha)
            if len(vistos) >= 6:
                break
    cols = list(saida[0].keys()) if saida else ["slug"]
    with open(f"{OUT}/canais/canais_pontos.csv", "w", newline="", encoding="utf-8") as fo:
        w = csv.DictWriter(fo, fieldnames=cols); w.writeheader(); w.writerows(saida)

    meta = {"params": PARAMS, "gdal": gdal.__version__, "mosaico_vrt_sha256": sha256(VRT),
            "entradas_sha256": {n: sha256(f"{ESIG}/{n}") for n in ("MA_c1.geojson", "MA_c2.geojson", "MA_c3.geojson")},
            "ponto_terreno_sha256": sha256(f"{OUT}/ponto_terreno.csv"),
            "pontos_criticos_sha256": sha256(f"{TOOLS}/pontos_criticos.csv"),
            "trechos": len(linhas_tr), "linhas_pontos": len(saida),
            "imagem_gdal": os.environ.get("GDAL_IMAGE", "")}
    with open(f"{OUT}/canais/canais_meta.json", "w", encoding="utf-8") as fo:
        json.dump(meta, fo, indent=2, ensure_ascii=False)
    print("trechos", len(linhas_tr), "linhas por ponto", len(saida))


if __name__ == "__main__":
    main()
