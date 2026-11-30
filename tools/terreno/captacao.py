#!/usr/bin/env python3
"""MAPi — captação a montante por ponto (onda 16, Fase 13; docs/PRE-REGISTRO-FISICA-CANAIS.md, regra A). Roda no container
GDAL (run.sh, etapa captacao). Só GDAL + numpy + stdlib; determinístico.

Por ponto: bacia D8 da regra (c) da Fase 3 (maior acumulação a <= 20 m do ponto, só em pixel a <= 6 m do eixo de uma via de
veículo; mesma janela de 2 km a 1 m e o mesmo Whitebox de area_regras.py), as bocas de lobo do ESIG dentro dela (menos as
que já são a entrada do ponto em capacidade_efetiva.json) e, para cada boca, as células cujo escoamento chega primeiro a ela
(a <= 3 m da boca, como na regra (b)) antes do ponto. Saída: /terreno/captacao/captacao.json.

Montagens: /terreno (mosaico.vrt, cobertura.csv), /tools/terreno (este dir), /esig (geojson do ESIG por ponto),
/cap/capacidade_efetiva.json (bocas da entrada de cada ponto).
"""
import hashlib, json, os, sys
import numpy as np

sys.path.insert(0, "/tools/terreno")
import terreno as T  # noqa: E402

RAIO_BOCA_M = 3.0
SEM_ROTULO, AO_PONTO, FORA = -9, -1, -2


def rotula_primeira_boca(par, alvo, bacia, exutorio=None):
    """Por célula: id da primeira boca de lobo que o escoamento D8 alcança; -1 = chega ao ponto (exutório) sem passar por
    boca; -2 = fora da bacia do ponto. par: índice flat a jusante (< 0 = terminal); alvo: id da boca por célula ou -1."""
    par = np.asarray(par, dtype=np.int64); alvo = np.asarray(alvo, dtype=np.int64); bacia = np.asarray(bacia, bool)
    lab = np.full(par.size, SEM_ROTULO, dtype=np.int64)
    term = par < 0
    if exutorio is not None:
        term = term.copy(); term[exutorio] = True
    lab[term & bacia] = AO_PONTO
    lab[~bacia] = FORA
    m = (alvo >= 0) & bacia
    lab[m] = alvo[m]
    p = np.where(term, np.arange(par.size), par)
    for _ in range(64):
        u = lab == SEM_ROTULO
        if not u.any():
            break
        lab[u] = lab[p[u]]
        p = p[p]
    lab[lab == SEM_ROTULO] = AO_PONTO
    return lab


def bocas_a_montante(bocas, excluir):
    """Bocas (x, y, objectid) que não são a entrada do ponto."""
    return [b for b in bocas if b[2] not in excluir]


def sha256(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for b in iter(lambda: f.read(1 << 20), b""):
            h.update(b)
    return h.hexdigest()


def main():
    import area_regras as AR
    out_dir = "/terreno/captacao"; os.makedirs(out_dir, exist_ok=True)
    cap = json.load(open("/cap/capacidade_efetiva.json", encoding="utf-8"))["pontos"]
    ds, gt = T.vrt_info(); b = ds.GetRasterBand(1)
    Wm, Hm = ds.RasterXSize, ds.RasterYSize
    import csv
    cob = {r["slug"]: r for r in csv.DictReader(open("/terreno/cobertura.csv", encoding="utf-8"))}
    apx = gt[1] * abs(gt[5])
    pontos = {}
    for p in T.le_pontos():
        slug = p["slug"]
        if cob.get(slug, {}).get("pixel_valido") != "True":
            pontos[slug] = {"area_qualquer_via_m2": None, "bocas": [], "bocas_excluidas": [], "motivo": "sem terreno"}
            continue
        ent = ((cap.get(slug, {}).get("componentes") or {}).get("entrada") or {}).get("objectids") or ""
        excluir = {int(x) for x in str(ent).split()}
        n, xo, yo, arr, gtw = T.le_janela(b, gt, p, Wm, Hm)
        W = n + 2
        X = gtw[0] + (np.arange(W) + 0.5) * gtw[1]; Y = gtw[3] + (np.arange(W) + 0.5) * gtw[5]
        XX, YY = np.meshgrid(X, Y)
        dist = np.hypot(XX - p["x"], YY - p["y"])
        valido = arr != T.ND
        linhas = AR.vias(slug)
        if not linhas:
            pontos[slug] = {"area_qualquer_via_m2": None, "bocas": [], "bocas_excluidas": sorted(excluir),
                            "motivo": "sem vias do OSM"}
            continue
        print(slug, "hidrologia...", flush=True)
        fill, par, ordem, acc = T.hidrologia(arr, gtw, slug)
        de = AR.dist_ao_eixo(XX, YY, linhas)
        res = AR.max_acc(acc, (dist <= 20) & (de <= 6) & valido, dist)
        if res is None:
            pontos[slug] = {"area_qualquer_via_m2": None, "bocas": [], "bocas_excluidas": sorted(excluir),
                            "motivo": "nenhum pixel de via a 20 m"}
            continue
        _, ei, ej = res
        ex = ei * W + ej
        bac = T.bacia_do_exutorio(par, ordem, arr.size, ex).reshape(arr.shape).astype(bool)
        area_c = float(bac.sum() * apx)
        bocas = bocas_a_montante(AR.bls(slug), excluir)
        alvo = np.full(arr.shape, -1, dtype=np.int64)
        dentro = []
        for (x, y, oid) in bocas:
            m = (np.hypot(XX - x, YY - y) <= RAIO_BOCA_M) & bac & valido
            if m.any():
                alvo[m & (alvo < 0)] = oid
                dentro.append((oid, round(float(np.hypot(x - p["x"], y - p["y"])), 1)))
        lab = rotula_primeira_boca(np.asarray(par), alvo.ravel(), bac.ravel(), exutorio=ex)
        lista = [{"objectid": oid, "area_m2": float((lab == oid).sum() * apx), "dist_ponto_m": d} for oid, d in dentro]
        lista = [x for x in lista if x["area_m2"] > 0]
        pontos[slug] = {"area_qualquer_via_m2": area_c, "exutorio_dist_m": round(float(dist[ei, ej]), 1),
                        "bocas": sorted(lista, key=lambda x: x["objectid"]), "bocas_excluidas": sorted(excluir),
                        "area_ao_ponto_sem_boca_m2": float((lab == AO_PONTO).sum() * apx), "motivo": None}
        print(slug, "área (c)", round(area_c), "m2; bocas a montante", len(lista), "; captam", round(sum(x["area_m2"] for x in lista)),
              "m2; chega direto ao ponto", round(pontos[slug]["area_ao_ponto_sem_boca_m2"]), "m2", flush=True)
    meta = {"params": {"regra": "regra (c) da Fase 3 (20 m, via a <= 6 m) e bocas do ESIG (TIPO = BL) a <= 3 m",
                       "raio_boca_m": RAIO_BOCA_M, "motor": os.environ.get("MOTOR", "whitebox")},
            "hashes": {"mosaico_vrt": sha256(T.VRT), "capacidade_efetiva": sha256("/cap/capacidade_efetiva.json")},
            "imagem_gdal": os.environ.get("GDAL_IMAGE", "")}
    json.dump({"pontos": pontos, **meta}, open(f"{out_dir}/captacao.json", "w", encoding="utf-8"), indent=1, ensure_ascii=False)


if __name__ == "__main__":
    main()
