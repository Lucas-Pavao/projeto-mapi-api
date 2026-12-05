#!/usr/bin/env python3
"""MAPi — ficha do lugar para qualquer coordenada (onda 19, etapa 1; docs/FICHA-DO-LUGAR.md, escrito antes de rodar).
Roda no container GDAL (run.sh, etapas ficha_cidade e ficha). Só GDAL + numpy + stdlib + o WhiteboxTools fixado;
determinístico. Nenhum descritor depende do nome do ponto.

  python3 -I ficha.py cidade   -> /terreno/ficha/cidade/{dem2,fill2,ptr2,acc2,hand2,slope2}.tif + cidade.meta.json
  python3 -I ficha.py pontos   -> /terreno/ficha/ficha.csv + ficha.meta.json   (lista em COORDENADAS, colunas slug,latitude,longitude)

Montagens: /terreno (mosaico.vrt e whitebox/), /tools/terreno (este dir), /dados /dados2 (folhas), /extratos
(docs/extratos do repositório, só leitura).
"""
from __future__ import annotations

import csv
import gzip
import hashlib
import json
import math
import os
import subprocess
import sys
import unicodedata

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

ND = -9999.0
RES = 2.0
A_REDE_M2 = 2.0e6            # ADR 0036 / generico.py
RAIO_RUA_M = 3.0
RAIO_DEPRESSAO_M = 5.0
SNAP_C_M = 20.0              # regra (c) da Fase 3
VIA_C_M = 6.0
SNAP_SEM_VIA_M = 10.0
FORA_DO_CANAL_M = 3.0
TRAVA_SNAP_M = 5.0            # emenda 2: trava da área da Fase 3, regra (a): A(20 m) / A(5 m)
TRAVA_RAZAO = 10.0         # emenda 1: exutório não pode ser célula de canal/rio do ESIG
MONTANTE_M = 50.0
BACIA_JANELA_M = 2000.0      # lado da janela da bacia para o volume
LAMINA_M = 0.15
MAX_CAMINHO_M = 5000.0
JANELA_CAMINHO_M = 12000.0   # cabe um caminho de 5 km para qualquer lado
DECL_RAIO_M = 50.0
BL_RAIO_M = 100.0
BL_COBERTURA_M = 500.0
CANAL_MAX_M = 1000.0
CANAL_BOMBA_M = 100.0
LEITO_RAIO_M = 10.0
DELTA_NR_M = 0.821           # ADR 0009, emenda 1
PREAMAR_MEDIA_NR_M = 2.082   # 4.232 preamares, tábua DHN 2021-2026 (docs/FICHA-DO-LUGAR.md)
VIAS_VEICULO = {"motorway", "trunk", "primary", "secondary", "tertiary", "unclassified", "residential", "service",
                "living_street", "motorway_link", "trunk_link", "primary_link", "secondary_link", "tertiary_link", "road"}
# código do ponteiro D8 do WhiteboxTools -> (dy, dx)
WBT_DIR = {1: (-1, 1), 2: (0, 1), 4: (1, 1), 8: (1, 0), 16: (1, -1), 32: (0, -1), 64: (-1, -1), 128: (-1, 0)}

OUT = "/terreno"
CID = f"{OUT}/ficha/cidade"
EXT = "/extratos"
COLUNAS = ["cota_rua_m", "prof_depressao_m", "area_ponto_m2", "area_montante_50m_m2", "vol_15cm_m3", "hand_m",
           "dist_drenagem_m", "dist_canal_m", "desnivel_canal_m", "rua_menos_preamar_m", "declividade_pct_50m", "bl_100m",
           "bomba_comporta"]


# ------------------------------------------------------------------ funções puras (testadas sem GDAL)
def norm_nome(s: str | None) -> str:
    """Nome de canal comparável: sem acento, minúsculo, só letras e dígitos separados por um espaço."""
    if not s:
        return ""
    t = "".join(c for c in unicodedata.normalize("NFKD", s) if not unicodedata.combining(c))
    t = "".join(c if (c.isascii() and c.isalnum()) else " " for c in t).lower()
    return " ".join(t.split())


def rua_menos_preamar(cota_rua_m: float | None) -> float | None:
    return None if cota_rua_m is None else round(cota_rua_m + DELTA_NR_M - PREAMAR_MEDIA_NR_M, 3)


def exutorio_regra_c(acc, dist_ponto, dist_via, valido, dist_canal=None, snap_m=SNAP_C_M):
    """Índice (i, j) da célula de maior acumulação a <= SNAP_C_M do ponto entre as a <= VIA_C_M de uma via; sem nenhuma,
    a de maior acumulação a <= SNAP_SEM_VIA_M. Emenda 1: células a <= FORA_DO_CANAL_M do eixo de canal/rio do ESIG ficam
    de fora (são canal, não rua). Devolve ((i, j) ou None, motivo)."""
    if dist_canal is not None:
        valido = valido & (dist_canal > FORA_DO_CANAL_M)
    cand = valido & (dist_ponto <= snap_m) & (dist_via <= VIA_C_M)
    motivo = None
    if not cand.any():
        cand = valido & (dist_ponto <= min(SNAP_SEM_VIA_M, snap_m))
        motivo = "SNAP_10M_SEM_VIA"
    if not cand.any():
        return None, "SEM_TERRENO"
    a = np.where(cand, acc, -1.0)
    k = int(np.argmax(a))          # empate: a primeira em ordem de linha (determinístico)
    return np.unravel_index(k, acc.shape), motivo


def trava_area(a20, a5):
    """Emenda 2 (trava da Fase 3): área instável se A(20 m) / A(5 m) > TRAVA_RAZAO."""
    return a20 is not None and a5 is not None and a5 > 0 and a20 / a5 > TRAVA_RAZAO


def bacia(ptr, alvo):
    """Máscara das células cujo escoamento D8 (códigos WBT_DIR) chega a `alvo` sem sair da janela (inclui o alvo)."""
    H, W = ptr.shape
    di = np.zeros(ptr.shape, np.int64)
    dj = np.zeros(ptr.shape, np.int64)
    for cod, (dy, dx) in WBT_DIR.items():
        m = ptr == cod
        di[m], dj[m] = dy, dx
    tem = (di != 0) | (dj != 0)
    ii, jj = np.indices(ptr.shape)
    ni, nj = ii + di, jj + dj
    dentro = tem & (ni >= 0) & (ni < H) & (nj >= 0) & (nj < W)
    idx = np.arange(ptr.size, dtype=np.int64)
    p = np.where(dentro.ravel(), (ni * W + nj).ravel(), idx)      # terminal aponta para si
    a = alvo[0] * W + alvo[1]
    p[a] = a                                                       # o alvo vira terminal: quem passa por ele para nele
    for _ in range(64):                                            # pointer jumping: 2^64 passos
        p2 = p[p]
        if np.array_equal(p2, p):
            break
        p = p2
    return (p == a).reshape(ptr.shape)


def volume_ate(nivel_m: float, dem, mascara, area_celula_m2: float = RES * RES) -> float:
    """Volume (m³) abaixo de `nivel_m` nas células da máscara com cota válida."""
    v = mascara & (dem != ND)
    return float(np.clip(nivel_m - dem[v], 0, None).sum() * area_celula_m2)


def caminho_ate_rede(ptr, acc_cel, inicio, a_rede_cel, res_m, max_m):
    """Segue o D8 desde `inicio` até a primeira célula com acc >= a_rede_cel. Devolve (célula ou None, comprimento_m)."""
    H, W = ptr.shape
    i, j = inicio
    comp = 0.0
    while True:
        if acc_cel[i, j] >= a_rede_cel:
            return (int(i), int(j)), comp
        d = WBT_DIR.get(int(ptr[i, j]))
        if d is None:
            return None, comp
        ni, nj = i + d[0], j + d[1]
        passo = res_m * (math.sqrt(2.0) if d[0] and d[1] else 1.0)
        if not (0 <= ni < H and 0 <= nj < W) or comp + passo > max_m:
            return None, comp
        i, j, comp = ni, nj, comp + passo


def dist_ponto_segmentos(x, y, segs):
    """Menor distância de (x, y) a segmentos [(x0, y0, x1, y1), ...] e o índice do mais próximo e o ponto projetado."""
    if not len(segs):
        return None, None, None
    s = np.asarray(segs, float)
    dx, dy = s[:, 2] - s[:, 0], s[:, 3] - s[:, 1]
    L2 = dx * dx + dy * dy
    u = np.where(L2 > 0, ((x - s[:, 0]) * dx + (y - s[:, 1]) * dy) / np.where(L2 > 0, L2, 1), 0.0)
    u = np.clip(u, 0, 1)
    px, py = s[:, 0] + u * dx, s[:, 1] + u * dy
    d = np.hypot(x - px, y - py)
    k = int(np.argmin(d))
    return float(d[k]), k, (float(px[k]), float(py[k]))


def conta_bl(x, y, bls_xy, raio_m, cobertura_m):
    """(contagem a <= raio, motivo): motivo SEM_CADASTRO_MI se não há boca nenhuma a <= cobertura."""
    if not len(bls_xy):
        return None, "SEM_CADASTRO_MI"
    d = np.hypot(bls_xy[:, 0] - x, bls_xy[:, 1] - y)
    if not (d <= cobertura_m).any():
        return None, "SEM_CADASTRO_MI"
    return int((d <= raio_m).sum()), None


def bomba_comporta(canal_nome, dist_canal_m, tabela_nomes):
    if canal_nome and dist_canal_m is not None and dist_canal_m <= CANAL_BOMBA_M and norm_nome(canal_nome) in tabela_nomes:
        return "SIM"
    return "SEM_INFORMACAO"


# ------------------------------------------------------------------ GDAL
def sha256(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for b in iter(lambda: f.read(1 << 20), b""):
            h.update(b)
    return h.hexdigest()


def cmd_cidade():
    from osgeo import gdal
    gdal.UseExceptions()
    os.makedirs(CID, exist_ok=True)
    wbt = f"{OUT}/whitebox/WBT/whitebox_tools"
    vrt = f"{OUT}/mosaico.vrt"
    dem = f"{CID}/dem2.tif"
    if not os.path.exists(dem):
        gdal.Warp(dem, vrt, xRes=RES, yRes=RES, resampleAlg="average", srcNodata=ND, dstNodata=ND,
                  outputType=gdal.GDT_Float32, creationOptions=["COMPRESS=DEFLATE"], targetAlignedPixels=True)

    def wb(*args):
        subprocess.run([wbt, f"--wd={CID}", "--compress_rasters=true", *args], check=True, stdout=subprocess.DEVNULL)

    passos = [("fill2.tif", ["-r=FillDepressions", "--dem=dem2.tif", "-o=fill2.tif"]),
              ("fillfix2.tif", ["-r=FillDepressions", "--dem=dem2.tif", "-o=fillfix2.tif", "--fix_flats"]),
              ("ptr2.tif", ["-r=D8Pointer", "--dem=fillfix2.tif", "-o=ptr2.tif"]),
              ("acc2.tif", ["-r=D8FlowAccumulation", "-i=ptr2.tif", "-o=acc2.tif", "--pntr", "--out_type=cells"]),
              ("str2.tif", ["-r=ExtractStreams", "--flow_accum=acc2.tif", "-o=str2.tif",
                            f"--threshold={int(A_REDE_M2 / (RES * RES))}"]),
              ("hand2.tif", ["-r=ElevationAboveStream", "--dem=fillfix2.tif", "--streams=str2.tif", "-o=hand2.tif"])]
    prontos = all(os.path.exists(f"{CID}/{t}") for t in ("fill2.tif", "ptr2.tif", "acc2.tif", "hand2.tif"))
    for saida, args in ([] if prontos else passos):
        if not os.path.exists(f"{CID}/{saida}"):
            print("whitebox:", args[0], flush=True)
            wb(*args)
    if not os.path.exists(f"{CID}/slope2.tif"):
        gdal.DEMProcessing(f"{CID}/slope2.tif", dem, "slope", slopeFormat="percent", computeEdges=True,
                           creationOptions=["COMPRESS=DEFLATE"])
    for t in ("fillfix2.tif", "str2.tif"):
        if os.path.exists(f"{CID}/{t}"):
            os.remove(f"{CID}/{t}")
    meta = {"res_m": RES, "a_rede_m2": A_REDE_M2, "vrt": vrt, "vrt_sha256": sha256(vrt),
            "whitebox": open(f"{OUT}/whitebox/versao.txt").read().strip() if os.path.exists(f"{OUT}/whitebox/versao.txt") else None,
            "gdal": gdal.__version__, "imagem_gdal": os.environ.get("GDAL_IMAGE"),
            "rasters": {t: sha256(f"{CID}/{t}") for t in ("dem2.tif", "fill2.tif", "ptr2.tif", "acc2.tif", "hand2.tif", "slope2.tif")}}
    json.dump(meta, open(f"{CID}/cidade.meta.json", "w"), indent=1, sort_keys=True)
    print(json.dumps(meta["rasters"], indent=1))


class Raster:
    def __init__(self, path):
        from osgeo import gdal
        self.ds = gdal.Open(path)
        self.b = self.ds.GetRasterBand(1)
        self.gt = self.ds.GetGeoTransform()
        self.W, self.H = self.ds.RasterXSize, self.ds.RasterYSize

    def janela(self, x, y, lado_m, fill=ND):
        """Bloco quadrado de lado ~lado_m centrado em (x, y), preenchido com `fill` fora da grade. Devolve (arr, i0, j0)
        com (i0, j0) = linha e coluna da grade do canto superior esquerdo do bloco."""
        n = int(math.ceil(lado_m / self.gt[1])) | 1
        cj = int(math.floor((x - self.gt[0]) / self.gt[1]))
        ci = int(math.floor((y - self.gt[3]) / self.gt[5]))
        i0, j0 = ci - n // 2, cj - n // 2
        arr = np.full((n, n), fill, dtype=np.float64)
        a0, b0 = max(i0, 0), max(j0, 0)
        a1, b1 = min(i0 + n, self.H), min(j0 + n, self.W)
        if a1 > a0 and b1 > b0:
            arr[a0 - i0:a1 - i0, b0 - j0:b1 - j0] = self.b.ReadAsArray(b0, a0, b1 - b0, a1 - a0).astype(np.float64)
        return arr, i0, j0

    def centros(self, i0, j0, n):
        X = self.gt[0] + (np.arange(j0, j0 + n) + 0.5) * self.gt[1]
        Y = self.gt[3] + (np.arange(i0, i0 + n) + 0.5) * self.gt[5]
        return np.meshgrid(X, Y)


def le_vias(path):
    from osgeo import osr
    import terreno as T
    t = osr.CoordinateTransformation(T.srs4326(), T.srs31985())
    segs = []
    for e in json.load(gzip.open(path, "rt", encoding="utf-8"))["elements"]:
        if e.get("type") != "way" or e.get("tags", {}).get("highway") not in VIAS_VEICULO:
            continue
        pts = [t.TransformPoint(g["lon"], g["lat"])[:2] for g in e["geometry"]]
        segs += [(a[0], a[1], b[0], b[1]) for a, b in zip(pts[:-1], pts[1:])]
    return np.asarray(segs, float)


def le_eixos_nomeados(paths):
    segs, nomes = [], []
    for p in paths:
        for f in json.load(open(p, encoding="utf-8"))["features"]:
            g, nome = f["geometry"], f["properties"].get("NOME")
            linhas = [g["coordinates"]] if g["type"] == "LineString" else g["coordinates"]
            for ln in linhas:
                for a, b in zip(ln[:-1], ln[1:]):
                    segs.append((a[0], a[1], b[0], b[1]))
                    nomes.append(nome)
    return np.asarray(segs, float), nomes


def dist_via_grade(XX, YY, segs, x, y, raio_m):
    """Distância de cada centro (XX, YY) ao eixo de via mais próximo, só com os segmentos perto do ponto."""
    if not len(segs):
        return np.full(XX.shape, np.inf)
    perto = (np.minimum(segs[:, 0], segs[:, 2]) <= x + raio_m) & (np.maximum(segs[:, 0], segs[:, 2]) >= x - raio_m) & \
            (np.minimum(segs[:, 1], segs[:, 3]) <= y + raio_m) & (np.maximum(segs[:, 1], segs[:, 3]) >= y - raio_m)
    d = np.full(XX.shape, np.inf)
    for x0, y0, x1, y1 in segs[perto]:
        dx, dy = x1 - x0, y1 - y0
        L2 = dx * dx + dy * dy
        u = np.clip(((XX - x0) * dx + (YY - y0) * dy) / L2, 0, 1) if L2 > 0 else 0.0
        d = np.minimum(d, np.hypot(XX - (x0 + u * dx), YY - (y0 + u * dy)))
    return d


def ficha_de(p, R, vias, canais, canais_nomes, bls, tabela):
    x, y = p["x"], p["y"]
    out = {c: None for c in COLUNAS}
    mot = {c: None for c in COLUNAS}
    falta = lambda cols, m: [mot.__setitem__(c, m) for c in cols]  # noqa: E731
    # cota da rua no MDT de 1 m
    m1, i0, j0 = R["mdt1"].janela(x, y, 2 * RAIO_RUA_M + 4)
    XX, YY = R["mdt1"].centros(i0, j0, m1.shape[0])
    sel = (np.hypot(XX - x, YY - y) <= RAIO_RUA_M) & (m1 != ND)
    if not sel.any():
        falta(COLUNAS[:-2], "SEM_TERRENO")
    else:
        rua = round(float(np.median(m1[sel])), 3)
        out["cota_rua_m"] = rua
        out["rua_menos_preamar_m"] = rua_menos_preamar(rua)
        # janela da bacia (2 m)
        dem, a0, b0 = R["dem2"].janela(x, y, BACIA_JANELA_M)
        fil, _, _ = R["fill2"].janela(x, y, BACIA_JANELA_M)
        ptr, _, _ = R["ptr2"].janela(x, y, BACIA_JANELA_M, fill=0)
        acc, _, _ = R["acc2"].janela(x, y, BACIA_JANELA_M, fill=0)
        X2, Y2 = R["dem2"].centros(a0, b0, dem.shape[0])
        dp = np.hypot(X2 - x, Y2 - y)
        val = dem != ND
        r5 = val & (dp <= RAIO_DEPRESSAO_M)
        out["prof_depressao_m"] = round(float((fil - dem)[r5].max()), 3) if r5.any() else None
        if not r5.any():
            mot["prof_depressao_m"] = "SEM_TERRENO"
        dv = dist_via_grade(X2, Y2, vias, x, y, SNAP_C_M + VIA_C_M + 5)
        dc = dist_via_grade(X2, Y2, canais, x, y, SNAP_C_M + FORA_DO_CANAL_M + 5)
        exu, motivo = exutorio_regra_c(acc, dp, dv, val, dc)
        if exu is None:
            falta(["area_ponto_m2", "area_montante_50m_m2", "vol_15cm_m3", "hand_m", "dist_drenagem_m"], "SEM_TERRENO")
        else:
            out["area_ponto_m2"] = float(acc[exu] * RES * RES)
            mot["area_ponto_m2"] = motivo
            e5, _ = exutorio_regra_c(acc, dp, dv, val, dc, snap_m=TRAVA_SNAP_M)
            a5 = float(acc[e5] * RES * RES) if e5 is not None else None
            out["area_5m_m2"] = a5
            if trava_area(out["area_ponto_m2"], a5):
                mot["area_ponto_m2"] = "TRAVA_AREA"
            mm = val & (dp <= MONTANTE_M)
            out["area_montante_50m_m2"] = float(acc[mm].max() * RES * RES)
            b = bacia(np.rint(ptr).astype(np.int64), exu)
            out["vol_15cm_m3"] = round(volume_ate(rua + LAMINA_M, dem, b), 1)
            borda = np.zeros(b.shape, bool); borda[[0, -1], :] = True; borda[:, [0, -1]] = True
            out["bacia_toca_janela"] = bool(b[borda].any())
            # HAND pelo caminho D8 até a rede (janela maior)
            pg, c0, d0 = R["ptr2"].janela(x, y, JANELA_CAMINHO_M, fill=0)
            ag, _, _ = R["acc2"].janela(x, y, JANELA_CAMINHO_M, fill=0)
            dg, _, _ = R["dem2"].janela(x, y, JANELA_CAMINHO_M)
            ini = (exu[0] + a0 - c0, exu[1] + b0 - d0)
            cel, comp = caminho_ate_rede(np.rint(pg).astype(np.int64), ag, ini, A_REDE_M2 / (RES * RES), RES, MAX_CAMINHO_M)
            if cel is None or dg[cel] == ND:
                falta(["hand_m", "dist_drenagem_m"], "SEM_DRENAGEM_5KM")
            else:
                out["hand_m"] = round(rua - float(dg[cel]), 3)
                out["dist_drenagem_m"] = round(comp, 1)
        sl, s0, t0 = R["slope2"].janela(x, y, 2 * DECL_RAIO_M + 4)
        XS, YS = R["slope2"].centros(s0, t0, sl.shape[0])
        ms = (np.hypot(XS - x, YS - y) <= DECL_RAIO_M) & (sl != ND) & (sl >= 0)
        out["declividade_pct_50m"] = round(float(sl[ms].mean()), 2) if ms.any() else None
        if not ms.any():
            mot["declividade_pct_50m"] = "SEM_TERRENO"
    # canal (emenda 1: fora da cobertura do ESIG do Recife, "sem cadastro", não "sem canal")
    out["bl_100m"], mot["bl_100m"] = conta_bl(x, y, bls, BL_RAIO_M, BL_COBERTURA_M)
    d, k, proj = dist_ponto_segmentos(x, y, canais)
    nome = canais_nomes[k] if k is not None else None
    if mot["bl_100m"] == "SEM_CADASTRO_MI":
        falta(["dist_canal_m", "desnivel_canal_m"], "SEM_CADASTRO_MA")
        nome = None
    elif d is None or d > CANAL_MAX_M:
        falta(["dist_canal_m", "desnivel_canal_m"], "SEM_CANAL_1KM")
        nome = None
    else:
        out["dist_canal_m"] = round(d, 1)
        lm, l0, k0 = R["mdt1"].janela(proj[0], proj[1], 2 * LEITO_RAIO_M + 4)
        XL, YL = R["mdt1"].centros(l0, k0, lm.shape[0])
        ml = (np.hypot(XL - proj[0], YL - proj[1]) <= LEITO_RAIO_M) & (lm != ND)
        if ml.any() and out["cota_rua_m"] is not None:
            out["desnivel_canal_m"] = round(out["cota_rua_m"] - float(lm[ml].min()), 3)
        else:
            mot["desnivel_canal_m"] = "SEM_TERRENO"
    out["canal_nome"] = nome
    out["bomba_comporta"] = bomba_comporta(nome, out["dist_canal_m"], tabela)
    for c in COLUNAS:
        out[f"{c}_motivo"] = mot[c]
    return out


def le_coordenadas(path):
    from osgeo import osr
    import terreno as T
    t = osr.CoordinateTransformation(T.srs4326(), T.srs31985())
    pts = []
    with open(path, encoding="utf-8") as f:
        for r in csv.DictReader(f):
            lat, lon = float(r["latitude"]), float(r["longitude"])
            xx, yy, _ = t.TransformPoint(lon, lat)
            pts.append({"slug": r["slug"], "latitude": lat, "longitude": lon, "x": xx, "y": yy})
    return pts


def cmd_pontos():
    from osgeo import gdal
    gdal.UseExceptions()
    coords = os.environ.get("COORDENADAS", "/tools/terreno/pontos_criticos.csv")
    saida = os.environ.get("FICHA_SAIDA", f"{OUT}/ficha/ficha.csv")
    R = {"mdt1": Raster(f"{OUT}/mosaico.vrt")}
    for t in ("dem2", "fill2", "ptr2", "acc2", "slope2"):
        R[t] = Raster(f"{CID}/{t}.tif")
    ent = {"vias": f"{EXT}/ficha-cidade/vias_osm_mosaico.json.gz", "bl": f"{EXT}/ficha-cidade/MI_c0_BL.geojson",
           "canais": f"{EXT}/esig-drenagem/cidade/MA_c2.geojson", "rios": f"{EXT}/esig-drenagem/cidade/MA_c3.geojson",
           "bombas": f"{EXT}/bombas-comportas.csv", "coordenadas": coords}
    vias = le_vias(ent["vias"])
    canais, nomes = le_eixos_nomeados([ent["canais"], ent["rios"]])
    bls = np.asarray([f["geometry"]["coordinates"][:2] for f in json.load(open(ent["bl"]))["features"]], float)
    tabela = {norm_nome(r["canal"]) for r in csv.DictReader(open(ent["bombas"], encoding="utf-8"))}
    linhas = []
    for p in le_coordenadas(coords):
        f = ficha_de(p, R, vias, canais, nomes, bls, tabela)
        linhas.append({"slug": p["slug"], "latitude": p["latitude"], "longitude": p["longitude"], **f})
        print(p["slug"], {k: f[k] for k in COLUNAS}, flush=True)
    os.makedirs(os.path.dirname(saida), exist_ok=True)
    campos = ["slug", "latitude", "longitude"] + COLUNAS + ["canal_nome", "bacia_toca_janela", "area_5m_m2"] + [f"{c}_motivo" for c in COLUNAS]
    with open(saida, "w", newline="", encoding="utf-8") as fh:
        w = csv.DictWriter(fh, fieldnames=campos, extrasaction="ignore", lineterminator="\n")
        w.writeheader()
        w.writerows(linhas)
    meta = {"receita": "docs/FICHA-DO-LUGAR.md", "parametros": {k: v for k, v in globals().items()
                                                                if k.isupper() and isinstance(v, (int, float))},
            "entradas": {k: sha256(v) for k, v in ent.items()},
            "cidade": json.load(open(f"{CID}/cidade.meta.json")), "saida_sha256": sha256(saida), "n": len(linhas)}
    json.dump(meta, open(saida.replace(".csv", ".meta.json"), "w"), indent=1, sort_keys=True, ensure_ascii=False)


if __name__ == "__main__":
    {"cidade": cmd_cidade, "pontos": cmd_pontos}[sys.argv[1]]()
