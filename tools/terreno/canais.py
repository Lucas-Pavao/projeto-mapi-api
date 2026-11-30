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


# ---------- canal ao lado do ponto (regra D do pré-registro) ----------
RAIO_CANAL_AO_LADO_M = 50.0      # trecho a <= 50 m do ponto
CORREDOR_M = 50.0                # curva cota-volume: 50 m de cada lado do eixo
CURVA_PASSO_M, CURVA_ALTURA_M = 0.05, 3.0
BACIA_RES_M, BACIA_BUFFER_M, BACIA_EIXO_M = 2.0, 2500.0, 5.0
PREAMAR_MAX_NR_M = MARE_NR["max_m"]
BOMBAS_CSV = os.environ.get("BOMBAS_CSV", "/extratos/bombas-comportas.csv")   # emenda 4 do pré-registro
NOME_CORRIGIDO = {"Av. Revife": "Av. Recife"}   # erro de digitação do cadastro (emenda 4)


def le_bombas(path=BOMBAS_CSV):
    """Bombas e comportas com fonte (docs/extratos/bombas-comportas.md), por slug. Sem arquivo: {} (bomba 0)."""
    try:
        with open(path, encoding="utf-8") as f:
            linhas_csv = list(csv.DictReader(f))
    except FileNotFoundError:
        return {}
    return {r["slug"]: {"n_bombas": int(r["n_bombas"]), "bomba_m3s": float(r["bomba_m3s"]),
                        "bomba_pessimista_m3s": float(r["bomba_pessimista_m3s"]),
                        "fonte_bomba": r.get("fonte_bomba") or None, "fonte_comporta": r.get("fonte_comporta") or None}
            for r in linhas_csv}


def nome_canal(nome):
    if nome is None:
        return None
    for errado, certo in NOME_CORRIGIDO.items():
        nome = nome.replace(errado, certo)
    return nome


def bacia_com_retentativa(calc, buffer_m):
    """calc(buffer_m) -> saída de bacia_do_canal. Se a bacia lateral tocar a borda, dobra a margem e refaz uma vez
    (emenda 4). Devolve a última saída, com a margem usada e as tentativas."""
    tentativas, out, b = [], None, buffer_m
    for b in (buffer_m, 2 * buffer_m):
        out = calc(b)
        tentativas.append({"buffer_m": b, "area_lateral_m2": out["area_lateral_m2"], "toca_borda": out["bacia_toca_borda"]})
        if not out["bacia_toca_borda"]:
            break
    return {**out, "bacia_buffer_m": b, "bacia_tentativas": tentativas}
# Chow (1959), Open-Channel Hydraulics, tab. 5-6, valores "normais" (docs/PRE-REGISTRO-FISICA-CANAIS.md, seção 4)
N_REVESTIMENTO = {"Placa de Concreto": 0.015, "Bloco de Concreto": 0.015, "Alvenaria de Pedra": 0.025,
                  "Gabião de Pedra": 0.025}
N_TERRA = 0.027
N_SEM_MANUTENCAO = 0.050


def curva_corredor(arr, mascara, base, passo=CURVA_PASSO_M, altura=CURVA_ALTURA_M, area_pixel=1.0):
    """Curva cota-volume do corredor: z acima da base (m) e volume (m3) de água entre o terreno e a cota base + z."""
    v = arr[mascara & ~np.isnan(arr)]
    z = np.round(np.arange(0.0, altura + passo / 2, passo), 4)
    vol = np.array([float(np.clip(base + zz - v, 0, None).sum()) * area_pixel for zz in z])
    return z, vol


def mascara_corredor(eixos, gt, shape, raio=CORREDOR_M):
    """Pixels (centro) a <= raio de algum segmento das polilinhas."""
    ny, nx = shape
    cx = gt[0] + (np.arange(nx) + 0.5) * gt[1]
    cy = gt[3] + (np.arange(ny) + 0.5) * gt[5]
    X, Y = np.meshgrid(cx, cy)
    m = np.zeros(shape, bool)
    for coords in eixos:
        for (x0, y0, *_), (x1, y1, *_) in zip(coords[:-1], coords[1:]):
            dx, dy = x1 - x0, y1 - y0
            L2 = dx * dx + dy * dy
            t = np.clip(((X - x0) * dx + (Y - y0) * dy) / L2, 0, 1) if L2 > 0 else 0.0
            m |= np.hypot(X - (x0 + t * dx), Y - (y0 + t * dy)) <= raio
    return m


def n_manning(revestimento, conservacao, obs):
    """(n central, n pessimista). Pessimista = canal sem manutenção quando regular/ruim ou com lixo, vegetação, assoreamento."""
    c = N_REVESTIMENTO.get(revestimento or "", N_TERRA)
    sujo = (conservacao in ("Regular", "Ruim")) or bool(flag(obs, "lixo", "vegeta", "assore"))
    return c, (N_SEM_MANUTENCAO if sujo else c)


def dados_capacidade(vazao, largura, profundidade, declividade):
    """Capacidade do canal: VAZAO do cadastro; sem ela, a seção (largura, profundidade, |declividade|) para Manning."""
    s = abs(declividade) if declividade not in (None, "") else None
    out = {"vazao_m3s": vazao if vazao not in (None, "", 0) else None, "largura_m": largura or None,
           "profundidade_m": profundidade or None, "declividade": s, "motivo_off": None}
    if out["vazao_m3s"] is None and (not out["largura_m"] or not out["profundidade_m"] or not s):
        out["motivo_off"] = "SEM_SECAO"
    return out


BURN_M = 10.0                     # rede do cadastro gravada no MDT antes do D8 (emenda 1)


def grava_rede(a, gtw_sem_anel, rede, prof=BURN_M):
    """Rebaixa em `prof` metros os pixels tocados pelos eixos da rede (canais e rios do cadastro): stream burning
    (Saunders, 1999), para o D8 seguir o leito em canal plano. Pixel nodata continua nodata."""
    ny, nx = a.shape
    drv = gdal.GetDriverByName("MEM")
    r = drv.Create("", nx, ny, 1, gdal.GDT_Byte); r.SetGeoTransform(gtw_sem_anel)
    ods = ogr.GetDriverByName("Memory").CreateDataSource("rede"); lyr = ods.CreateLayer("rede", srs(31985), ogr.wkbLineString)
    for coords in rede:
        g = ogr.Geometry(ogr.wkbLineString)
        for c in coords:
            g.AddPoint_2D(c[0], c[1])
        f = ogr.Feature(lyr.GetLayerDefn()); f.SetGeometry(g); lyr.CreateFeature(f)
    gdal.RasterizeLayer(r, [1], lyr, burn_values=[1], options=["ALL_TOUCHED=TRUE"])
    m = r.GetRasterBand(1).ReadAsArray().astype(bool)
    out = a.copy()
    ok = m & (out != ND)
    out[ok] -= prof
    return out, int(ok.sum())


UNK, CANAL, OUTRA, NADA = 0, 1, 2, 3


def rotula_destino(par, canal, outra):
    """Para cada célula, o primeiro corpo d'água que o escoamento D8 alcança: CANAL (este canal), OUTRA (outro canal ou rio
    do cadastro) ou NADA (saída da janela, depressão sem saída, nodata). par: índice flat a jusante (-1 saída, -2 nodata)."""
    par = np.asarray(par, dtype=np.int64)
    lab = np.full(par.size, UNK, dtype=np.int8)
    lab[par < 0] = NADA
    lab[outra] = OUTRA
    lab[canal] = CANAL
    p = np.where(par < 0, np.arange(par.size), par)
    for _ in range(64):
        u = lab == UNK
        if not u.any():
            break
        lab[u] = lab[p[u]]
        p = p[p]
    lab[lab == UNK] = NADA
    return lab


def bacia_do_canal(mdt, eixos, slug, aprox_xy=None, rede=None, buffer_m=BACIA_BUFFER_M):
    """Acumulação D8 no MDT reamostrado a 2 m (média), com o Whitebox da etapa atributos: a maior a <= 5 m do eixo do
    canal inteiro (pode cair no rio que recebe o canal) e a maior a <= 5 m do eixo e a <= 25 m da aproximação ao ponto
    (a água que passa pelo canal na altura do ponto)."""
    import sys
    sys.path.insert(0, TOOLS)
    import terreno as T
    xs = [c[0] for e in eixos for c in e]; ys = [c[1] for e in eixos for c in e]
    cx, cy = (min(xs) + max(xs)) / 2, (min(ys) + max(ys)) / 2
    lado = max(max(xs) - min(xs), max(ys) - min(ys)) + 2 * buffer_m
    n = int(math.ceil(lado / BACIA_RES_M))
    x0, y1 = cx - n * BACIA_RES_M / 2, cy + n * BACIA_RES_M / 2
    ds = gdal.Warp("", VRT, format="MEM", outputBounds=(x0, y1 - n * BACIA_RES_M, x0 + n * BACIA_RES_M, y1),
                   xRes=BACIA_RES_M, yRes=BACIA_RES_M, resampleAlg="average", srcNodata=ND, dstNodata=ND)
    a = ds.GetRasterBand(1).ReadAsArray().astype(np.float64)
    gravados = 0
    if rede:
        a, gravados = grava_rede(a, (x0, BACIA_RES_M, 0, y1, 0, -BACIA_RES_M), rede)
    arr = np.full((n + 2, n + 2), ND); arr[1:-1, 1:-1] = a
    gtw = (x0 - BACIA_RES_M, BACIA_RES_M, 0, y1 + BACIA_RES_M, 0, -BACIA_RES_M)
    w = T.executa_whitebox(f"canal_{slug}", arr, gtw)
    m = mascara_corredor(eixos, gtw, arr.shape, raio=BACIA_EIXO_M)
    lateral, toca = None, None
    if rede:
        rm = np.zeros(arr.shape, bool)
        r_mask, _n = grava_rede(np.zeros((n, n)), (x0, BACIA_RES_M, 0, y1, 0, -BACIA_RES_M), rede, prof=1.0)
        rm[1:-1, 1:-1] = r_mask < 0
        par = T.par_do_whitebox(w["ptr"], arr != ND)
        lab = rotula_destino(par, m.ravel(), (rm & ~m).ravel()).reshape(arr.shape)
        lateral = float((lab == CANAL).sum()) * BACIA_RES_M ** 2
        toca = bool((lab[[1, -2], :] == CANAL).any() or (lab[:, [1, -2]] == CANAL).any())
    acc = np.where(m, w["acc"], 0)
    k = np.unravel_index(int(np.argmax(acc)), acc.shape)
    out = {"area_max_eixo_m2": float(acc[k]) * BACIA_RES_M ** 2, "janela_m": n * BACIA_RES_M,
           "pixel_max_xy": [gtw[0] + (k[1] + 0.5) * BACIA_RES_M, gtw[3] - (k[0] + 0.5) * BACIA_RES_M],
           "area_aproximacao_m2": None, "bacia_toca_borda": toca, "pixels_gravados": gravados, "area_lateral_m2": lateral}
    if aprox_xy is not None:
        ny, nx = acc.shape
        X, Y = np.meshgrid(gtw[0] + (np.arange(nx) + 0.5) * BACIA_RES_M, gtw[3] - (np.arange(ny) + 0.5) * BACIA_RES_M)
        acc_a = np.where(np.hypot(X - aprox_xy[0], Y - aprox_xy[1]) <= PARAMS["raio_aproximacao_m"], acc, 0)
        ka = np.unravel_index(int(np.argmax(acc_a)), acc_a.shape)
        out["area_aproximacao_m2"] = float(acc_a[ka]) * BACIA_RES_M ** 2
    return out


def cmd_ponto():
    """canal_ponto.json: um registro por ponto crítico com trecho de canal a <= 50 m (regra D do pré-registro)."""
    os.makedirs(f"{OUT}/canais", exist_ok=True)
    mdt = Mdt()
    trechos, canais = le_geojson("MA_c1.geojson"), le_geojson("MA_c2.geojson")
    canal_por_cod = {f["properties"].get("CODIGO"): f["properties"] for f in canais}
    rede = [c for f in trechos + le_geojson("MA_c3.geojson") for c in linhas(f["geometry"])]
    with open(f"{TOOLS}/pontos_criticos.csv", encoding="utf-8") as f:
        pts = list(csv.DictReader(f))
    cota = {}
    with open(f"{OUT}/ponto_terreno.csv", encoding="utf-8") as f:
        for r in csv.DictReader(f):
            # raio de 3 m: o mesmo de point_terrain.street_elevation_m, que a API manda ao vivo (emenda 3)
            cota[r["slug"]] = float(r["cota_rua_m_raio3m"])
    tr = osr.CoordinateTransformation(srs(4326), srs(31985))
    bombas = le_bombas()
    out = {}
    for p in pts:
        x, y, _ = tr.TransformPoint(float(p["longitude"]), float(p["latitude"]))
        P = ogr.Geometry(ogr.wkbPoint); P.AddPoint_2D(x, y)
        perto = sorted(((ogr.CreateGeometryFromJson(json.dumps(f["geometry"])).Distance(P), f) for f in trechos),
                       key=lambda t: t[0])
        if not perto or perto[0][0] > RAIO_CANAL_AO_LADO_M:
            continue
        d, ft = perto[0]
        pr = ft["properties"]; cod = pr.get("COD_CAD_CANAL")
        do_canal = [f for f in trechos if f["properties"].get("COD_CAD_CANAL") == cod]
        eixos = [c for f in do_canal for c in linhas(f["geometry"])]
        # base e margem na aproximação (mesma leitura do levantamento)
        am = perfil(mdt, [c for c in linhas(ft["geometry"])][0], pr.get("LARGURA"))
        for c in linhas(ft["geometry"])[1:]:
            am += perfil(mdt, c, pr.get("LARGURA"))
        k = int(np.argmin([math.hypot(s[0] - x, s[1] - y) for s in am]))
        perto_am = [s for s in am if math.hypot(s[0] - am[k][0], s[1] - am[k][1]) <= PARAMS["raio_aproximacao_m"]]
        base = float(np.nanmin([s[2] for s in perto_am])); margem = float(np.nanmedian([s[3] for s in perto_am]))
        # curva do corredor no MDT de 1 m
        xs = [c[0] for e in eixos for c in e]; ys = [c[1] for e in eixos for c in e]
        j = mdt.janela(min(xs) - CORREDOR_M - 2, min(ys) - CORREDOR_M - 2, max(xs) + CORREDOR_M + 2, max(ys) + CORREDOR_M + 2)
        a, jx0, jy0, dx, dy = j
        m = mascara_corredor(eixos, (jx0, dx, 0, jy0, 0, dy), a.shape)
        z, v = curva_corredor(a, m, base, area_pixel=abs(dx * dy))
        v = v - v[0]   # armazenamento acima da base (o que já está abaixo dela no corredor não conta)
        cp = canal_por_cod.get(cod, {})
        cap = dados_capacidade(cp.get("VAZAO"), cp.get("LARGURA_MED"), cp.get("PROFUNDIDADE_MED"), cp.get("DECLIVIDADE"))
        n_c, n_p = n_manning(pr.get("TIPO_REVESTIMENTO"), pr.get("ESTADO_CONSERVACAO"), pr.get("OBSERVACOES"))
        rua = cota[p["slug"]]
        comporta = ("CADASTRO" if any(flag(f["properties"].get("OBSERVACOES"), "comporta") for f in do_canal)
                    else ("PRESUMIDA" if rua + DELTA_NR_M < PREAMAR_MAX_NR_M else None))
        bacia = bacia_com_retentativa(lambda b: bacia_do_canal(mdt, eixos, p["slug"], aprox_xy=(am[k][0], am[k][1]),
                                                              rede=rede, buffer_m=b), BACIA_BUFFER_M)
        bb = bombas.get(p["slug"], {})
        out[p["slug"]] = {
            "canal": nome_canal(pr.get("NOME")), "canal_cadastro": pr.get("NOME"), "codigo": cod, "trechos": sorted(f["properties"].get("TRECHO") for f in do_canal),
            "trecho_ao_lado": pr.get("TRECHO"), "distancia_m": round(d, 1), "cota_rua_mdt_m": rua,
            "margem_mdt_m": round(margem, 3), "base_mdt_m": round(base, 3),
            "area_bacia_m2": round(bacia["area_lateral_m2"], 0), "area_aproximacao_m2": round(bacia["area_aproximacao_m2"], 0), "area_max_eixo_m2": round(bacia["area_max_eixo_m2"], 0),
            "pixel_max_eixo_dist_m": round(math.hypot(bacia["pixel_max_xy"][0] - x, bacia["pixel_max_xy"][1] - y), 0),
            "bacia_toca_borda": bacia["bacia_toca_borda"], "bacia_janela_m": bacia["janela_m"], "bacia_buffer_m": bacia["bacia_buffer_m"], "bacia_tentativas": bacia["bacia_tentativas"], "pixels_gravados": bacia["pixels_gravados"],
            "z_curva_m": [float(t) for t in z], "v_curva_m3": [round(float(t), 3) for t in v],
            "vazao_m3s": cap["vazao_m3s"], "largura_m": cap["largura_m"], "profundidade_m": cap["profundidade_m"],
            "declividade": cap["declividade"], "n_central": n_c, "n_pessimista": n_p, "comporta": comporta,
            "bomba_m3s": bb.get("bomba_m3s", 0.0), "bomba_pessimista_m3s": bb.get("bomba_pessimista_m3s", 0.0),
            "n_bombas": bb.get("n_bombas", 0), "fonte_bomba": bb.get("fonte_bomba"), "fonte_comporta": bb.get("fonte_comporta"),
            "motivo_off": cap["motivo_off"],
            "revestimento": pr.get("TIPO_REVESTIMENTO"), "conservacao": pr.get("ESTADO_CONSERVACAO"),
        }
        print(p["slug"], pr.get("NOME"), round(d, 1), "m; bacia lateral", round(bacia["area_lateral_m2"]), "m2; na aproximação", round(bacia["area_aproximacao_m2"]), "m2; máx. no eixo", round(bacia["area_max_eixo_m2"]), "m2; base", round(base, 3),
              "margem", round(margem, 3), "rua", rua, "comporta", comporta, "vazao", cap["vazao_m3s"])
    meta = {"pre_registro": "projeto-mapi-api/docs/PRE-REGISTRO-FISICA-CANAIS.md (regra D)",
            "params": {"raio_canal_ao_lado_m": RAIO_CANAL_AO_LADO_M, "corredor_m": CORREDOR_M, "curva_passo_m": CURVA_PASSO_M,
                       "curva_altura_m": CURVA_ALTURA_M, "bacia_res_m": BACIA_RES_M, "bacia_buffer_m": BACIA_BUFFER_M, "bacia_buffer_regra": "dobra uma vez se a bacia lateral tocar a borda (emenda 4)",
                       "bacia_eixo_m": BACIA_EIXO_M, "bacia_regra": "rede do cadastro (canais e rios) gravada no MDT a 2 m (-10 m, ALL_TOUCHED), D8 (Whitebox); área = células cujo escoamento chega primeiro a este canal (a <= 5 m do eixo de algum trecho) sem passar antes por outro canal ou rio do cadastro (emenda 1 do pré-registro)", "burn_m": BURN_M, "delta_nr_m": DELTA_NR_M, "preamar_max_nr_m": PREAMAR_MAX_NR_M,
                       "n": {"revestimento": N_REVESTIMENTO, "terra": N_TERRA, "sem_manutencao": N_SEM_MANUTENCAO,
                             "fonte": "Chow (1959), Open-Channel Hydraulics, tab. 5-6"}},
            "hashes": {"mosaico_vrt": sha256(VRT), "ponto_terreno": sha256(f"{OUT}/ponto_terreno.csv"),
                       **{n: sha256(f"{ESIG}/{n}") for n in ("MA_c1.geojson", "MA_c2.geojson")},
                       "bombas_comportas_csv": sha256(BOMBAS_CSV) if os.path.exists(BOMBAS_CSV) else None},
            "bombas_fonte": "projeto-mapi-api/docs/extratos/bombas-comportas.md (emenda 4)",
            "imagem_gdal": os.environ.get("GDAL_IMAGE", "")}
    with open(f"{OUT}/canais/canal_ponto.json", "w", encoding="utf-8") as fo:
        json.dump({"pontos": out, **meta}, fo, indent=1, ensure_ascii=False)


def cmd_levantamento():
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
    import sys
    {"levantamento": cmd_levantamento, "ponto": cmd_ponto}[sys.argv[1] if len(sys.argv) > 1 else "levantamento"]()
