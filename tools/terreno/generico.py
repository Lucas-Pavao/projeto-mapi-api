#!/usr/bin/env python3
"""MAPi — drenagem a jusante pelo MDT, para o balde genérico (onda 16, Fase 14; docs/PRE-REGISTRO-BALDE-GENERICO.md, seção 3).
Roda no container GDAL (run.sh, etapa generico). Só GDAL + numpy + stdlib + o WhiteboxTools fixado; determinístico.

Por coordenada (pontos_criticos.csv ou o CSV em COORDENADAS, mesmas colunas): a cota da rua (mediana do MDT de 1 m no raio de
3 m, como em terreno.py) e, numa janela de 6 km a 2 m (média), o caminho D8 a partir da célula do ponto até a primeira célula
com área acumulada >= A_rede, para cada A_rede candidato. Nos pontos do Recife mede a distância da célula de drenagem ao eixo
de canal ou rio do ESIG e escolhe A_rede pela regra do pré-registro. Não usa nada do cadastro no fluxo.

Montagens: /terreno (mosaico.vrt), /tools/terreno (este dir), /esig (docs/extratos/esig-drenagem/cidade, opcional).
Saída: /terreno/generico/generico.json.
"""
import csv
import hashlib
import json
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import terreno as T  # noqa: E402

ND = T.ND
OUT = T.OUT
ESIG = "/esig"
RES_M = 2.0
JANELA_M = 6000.0                 # caminho de até 2 km cabe com 1 km de folga para cada lado
MAX_CAMINHO_M = 2000.0
A_REDE_CANDIDATOS_KM2 = (0.1, 0.25, 0.5, 1.0, 2.0)
A_REDE_PROPOSTO_KM2 = 0.5
RAIO_RUA_M = 3.0                  # emenda 3 da Fase 13
LIMITE_ESIG_M = 50.0              # raio de "canal ao lado" da Fase 13 (canais.RAIO_CANAL_AO_LADO_M)
MINIMO_CONFERE = 3
CONFERE_ESIG = ("AV_RECIFE_IBURA", "CIN_UFPE", "AGAMENON_DERBY", "MASCARENHAS_IMBIRIBEIRA")
COORDENADAS = os.environ.get("COORDENADAS", f"{T.TOOLS}/pontos_criticos.csv")


def caminho_a_jusante(ptr, acc_m2, inicio, a_rede_m2, res_m, max_m):
    """Segue o ponteiro D8 do Whitebox (códigos de T.WBT_DIR; outro valor = sem saída) a partir de `inicio` até a primeira
    célula com acc_m2 >= a_rede_m2. Devolve {celula (linha, coluna) ou None, comprimento_m, motivo}."""
    H, W = ptr.shape
    i, j = inicio
    comp = 0.0
    while True:
        if acc_m2[i, j] >= a_rede_m2:
            return {"celula": (int(i), int(j)), "comprimento_m": comp, "motivo": None}
        d = T.WBT_DIR.get(int(ptr[i, j]))
        if d is None:
            return {"celula": None, "comprimento_m": comp, "motivo": "SEM_DRENAGEM"}
        ni, nj = i + d[0], j + d[1]
        passo = res_m * (math.sqrt(2.0) if d[0] and d[1] else 1.0)
        if not (0 <= ni < H and 0 <= nj < W) or comp + passo > max_m:
            return {"celula": None, "comprimento_m": comp, "motivo": "SEM_DRENAGEM"}
        i, j, comp = ni, nj, comp + passo


def escolhe_a_rede(dist, limite_m, minimo, proposto):
    """dist: {a_rede_km2: {slug: distância ao ESIG (m) ou None}}. O proposto se tiver >= `minimo` pontos a <= limite_m;
    senão o candidato com mais pontos; empate pelo menor |log(a/proposto)|, depois pelo maior."""
    ok = {a: sum(1 for v in d.values() if v is not None and v <= limite_m) for a, d in dist.items()}
    if ok.get(proposto, 0) >= minimo:
        return proposto
    return max(ok, key=lambda a: (ok[a], -round(abs(math.log(a / proposto)), 12), a))


def dist_ponto_linhas(x, y, linhas):
    """Menor distância de (x, y) às polilinhas; None sem segmento."""
    best = None
    for ln in linhas:
        for (x0, y0), (x1, y1) in zip([c[:2] for c in ln[:-1]], [c[:2] for c in ln[1:]]):
            dx, dy = x1 - x0, y1 - y0
            L2 = dx * dx + dy * dy
            u = 0.0 if L2 == 0 else min(1.0, max(0.0, ((x - x0) * dx + (y - y0) * dy) / L2))
            d = math.hypot(x - (x0 + u * dx), y - (y0 + u * dy))
            best = d if best is None else min(best, d)
    return best


def alcanca(par, alvo):
    """Células cujo escoamento D8 passa por `alvo` (inclui o alvo). par: índice flat a jusante (< 0 = terminal)."""
    par = np.asarray(par, dtype=np.int64)
    p = np.where(par >= 0, par, np.arange(par.size))
    p[alvo] = alvo
    for _ in range(64):
        p2 = p[p]
        if np.array_equal(p2, p):
            break
        p = p2
    return p == alvo


def cota_rua(arr, gt, x, y, raio):
    """Mediana dos pixels válidos cujo centro está a <= raio de (x, y), como em terreno.py (cmd_atributos)."""
    H, W = arr.shape
    X = gt[0] + (np.arange(W) + 0.5) * gt[1]; Y = gt[3] + (np.arange(H) + 0.5) * gt[5]
    XX, YY = np.meshgrid(X, Y)
    m = (np.hypot(XX - x, YY - y) <= raio) & (arr != ND)
    return round(float(np.median(arr[m])), 3) if m.any() else None


def sha256(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for b in iter(lambda: f.read(1 << 20), b""):
            h.update(b)
    return h.hexdigest()


def le_coordenadas(path):
    from osgeo import osr
    t = osr.CoordinateTransformation(T.srs4326(), T.srs31985())
    out = []
    with open(path, encoding="utf-8") as f:
        for r in csv.DictReader(f):
            lat, lon = float(r["latitude"]), float(r["longitude"])
            x, y, _ = t.TransformPoint(lon, lat)
            out.append({"slug": r["slug"], "nome": r.get("nome", ""), "latitude": lat, "longitude": lon, "x": x, "y": y})
    return out


def eixos_esig():
    """Eixos de trechos de canal (MA_c1) e rios (MA_c3) do ESIG, em EPSG:31985; [] sem a montagem."""
    import canais as K
    if not os.path.isdir(ESIG):
        return [], {}
    eixos, hashes = [], {}
    for nome in ("MA_c1.geojson", "MA_c3.geojson"):
        for f in K.le_geojson(nome):
            eixos += K.linhas(f["geometry"])
        hashes[nome] = sha256(f"{ESIG}/{nome}")
    return eixos, hashes


def rua_no_mdt(b, gt, Wm, Hm, x, y):
    """Cota da rua no MDT de 1 m, num bloco alinhado à grade do mosaico em volta do ponto."""
    r = int(math.ceil(RAIO_RUA_M)) + 2
    col = int(math.floor((x - gt[0]) / gt[1])); lin = int(math.floor((y - gt[3]) / gt[5]))
    c0, l0 = max(col - r, 0), max(lin - r, 0); c1, l1 = min(col + r + 1, Wm), min(lin + r + 1, Hm)
    if c1 <= c0 or l1 <= l0:
        return None
    a = b.ReadAsArray(c0, l0, c1 - c0, l1 - l0).astype(np.float64)
    return cota_rua(a, (gt[0] + c0 * gt[1], gt[1], 0, gt[3] + l0 * gt[5], 0, gt[5]), x, y, RAIO_RUA_M)


def janela_2m(x, y):
    """MDT reamostrado a 2 m (média) numa janela de JANELA_M centrada em (x, y), com anel de nodata (como em
    canais.bacia_do_canal, sem gravar a rede do cadastro). Devolve (arr com anel, gtw)."""
    from osgeo import gdal
    n = int(math.ceil(JANELA_M / RES_M))
    x0, y1 = x - n * RES_M / 2, y + n * RES_M / 2
    ds = gdal.Warp("", T.VRT, format="MEM", outputBounds=(x0, y1 - n * RES_M, x0 + n * RES_M, y1),
                   xRes=RES_M, yRes=RES_M, resampleAlg="average", srcNodata=ND, dstNodata=ND)
    arr = np.full((n + 2, n + 2), ND)
    arr[1:-1, 1:-1] = ds.GetRasterBand(1).ReadAsArray().astype(np.float64)
    return arr, (x0 - RES_M, RES_M, 0, y1 + RES_M, 0, -RES_M)


def drenagem_do_ponto(p, eixos):
    arr, gtw = janela_2m(p["x"], p["y"])
    ini = (int(math.floor((gtw[3] - p["y"]) / RES_M)), int(math.floor((p["x"] - gtw[0]) / RES_M)))
    if arr[ini] == ND:
        return {str(a): {"motivo": "SEM_TERRENO"} for a in A_REDE_CANDIDATOS_KM2}
    w = T.executa_whitebox(f"generico_{p['slug']}", arr, gtw)
    ptr = np.rint(w["ptr"]).astype(np.int64)
    acc_m2 = w["acc"] * RES_M * RES_M
    par = T.par_do_whitebox(ptr, arr != ND)
    H, W = arr.shape
    borda = np.zeros(arr.shape, bool); borda[[1, -2], :] = True; borda[:, [1, -2]] = True
    out = {}
    for a in A_REDE_CANDIDATOS_KM2:
        c = caminho_a_jusante(ptr, acc_m2, ini, a * 1e6, RES_M, MAX_CAMINHO_M)
        if c["celula"] is None:
            out[str(a)] = {"caminho_m": round(c["comprimento_m"], 1), "motivo": c["motivo"]}
            continue
        i, j = c["celula"]
        xc, yc = gtw[0] + (j + 0.5) * RES_M, gtw[3] - (i + 0.5) * RES_M
        cota = None if arr[i, j] == ND else round(float(arr[i, j]), 3)
        toca = bool(alcanca(par, i * W + j).reshape(arr.shape)[borda].any())
        de = dist_ponto_linhas(xc, yc, eixos) if eixos else None
        out[str(a)] = {"x": round(xc, 1), "y": round(yc, 1), "cota_mdt_m": cota, "area_acumulada_m2": float(acc_m2[i, j]),
                       "caminho_m": round(c["comprimento_m"], 1),
                       "dist_euclid_m": round(math.hypot(xc - p["x"], yc - p["y"]), 1),
                       "dist_esig_m": None if de is None else round(de, 1), "bacia_toca_borda": toca,
                       "motivo": "DRENAGEM_SEM_COTA" if cota is None else None}
    return out


def main():
    from osgeo import gdal
    out_dir = f"{OUT}/generico"; os.makedirs(out_dir, exist_ok=True)
    ds = gdal.Open(T.VRT); b = ds.GetRasterBand(1); gt = ds.GetGeoTransform()
    eixos, h_esig = eixos_esig()
    pontos = {}
    for p in le_coordenadas(COORDENADAS):
        rua = rua_no_mdt(b, gt, ds.RasterXSize, ds.RasterYSize, p["x"], p["y"])
        reg = {"x": round(p["x"], 2), "y": round(p["y"], 2), "rua_mdt_m": rua}
        if rua is None:
            pontos[p["slug"]] = {**reg, "drenagem": {}, "soleira_mdt_m": None, "hand_m": None, "motivo": "SEM_TERRENO"}
            continue
        print(p["slug"], "rua", rua, "m; hidrologia...", flush=True)
        reg["drenagem"] = drenagem_do_ponto(p, eixos)
        pontos[p["slug"]] = reg
    conf = {str(a): {s: (pontos.get(s, {}).get("drenagem", {}).get(str(a)) or {}).get("dist_esig_m") for s in CONFERE_ESIG
                     if s in pontos} for a in A_REDE_CANDIDATOS_KM2}
    a_rede = escolhe_a_rede({float(a): d for a, d in conf.items()}, LIMITE_ESIG_M, MINIMO_CONFERE, A_REDE_PROPOSTO_KM2)
    for s, reg in pontos.items():
        if "drenagem" not in reg or reg.get("motivo") == "SEM_TERRENO":
            continue
        d = reg["drenagem"].get(str(a_rede), {})
        sol = d.get("cota_mdt_m") if d.get("motivo") is None else None
        reg["soleira_mdt_m"] = sol
        reg["hand_m"] = None if sol is None else round(reg["rua_mdt_m"] - sol, 3)
        reg["motivo"] = d.get("motivo")
        print(s, "rua", reg["rua_mdt_m"], "soleira", sol, "HAND", reg["hand_m"], "motivo", reg["motivo"], flush=True)
    meta = {"a_rede_km2": a_rede, "conferencia_esig": conf,
            "params": {"res_m": RES_M, "janela_m": JANELA_M, "max_caminho_m": MAX_CAMINHO_M,
                       "a_rede_candidatos_km2": list(A_REDE_CANDIDATOS_KM2), "a_rede_proposto_km2": A_REDE_PROPOSTO_KM2,
                       "raio_rua_m": RAIO_RUA_M, "limite_esig_m": LIMITE_ESIG_M, "minimo_confere": MINIMO_CONFERE,
                       "confere_esig": list(CONFERE_ESIG),
                       "regra": "D8 do Whitebox no MDT de 2 m (média), a partir da célula do ponto, até a primeira célula com "
                                "área acumulada >= A_rede; soleira = cota do MDT de 2 m nessa célula, antes do preenchimento",
                       "motor": "WhiteboxTools v2.4.0 (FillDepressions --fix_flats, D8Pointer, D8FlowAccumulation)"},
            "hashes": {"mosaico_vrt": sha256(T.VRT), "coordenadas": sha256(COORDENADAS),
                       "generico_py": sha256(os.path.abspath(__file__)), **h_esig},
            "imagem_gdal": os.environ.get("GDAL_IMAGE", "")}
    print("conferência ESIG (m):", json.dumps(conf), "-> A_rede", a_rede, "km2", flush=True)
    json.dump({"pontos": pontos, **meta}, open(f"{out_dir}/generico.json", "w", encoding="utf-8"), indent=1,
              ensure_ascii=False)


if __name__ == "__main__":
    main()
