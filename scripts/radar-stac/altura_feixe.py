"""Distância de cada radar do STAC do INPE até Ibura e a 50 e 100 km a leste, e altura do feixe mais baixo (Terra 4/3).

Uso: python scripts/radar-stac/altura_feixe.py   (sem internet; os bbox vêm de itens do STAC consultados em 2026-12-12)

Suposições, todas a conferir no NetCDF quando os dados forem baixados (fase R3):
- posição do radar = centro do bbox dos itens (o CAPPI é uma grade centrada no radar);
- elevação mais baixa = 0,5°, largura do feixe = 1,0° (base = 0,0°, topo = 1,0°);
- altura da antena = 0 (as alturas são acima da antena; somar a altitude do sítio).
Fórmula: h = sqrt(r² + (k·a)² + 2·r·k·a·sen θ) − k·a, com k = 4/3 e a = 6371 km (Doviak e Zrnić, 1993, eq. 2.28b),
tomando a distância no solo como distância inclinada (erro < 0,1% a 250 km).
"""
import math

R = 6371.0
KA = 4 / 3 * R
EL, LARGURA = 0.5, 1.0
# bbox (oeste, sul, leste, norte) de um item de cada radar: cemaden_maceio_202005022350, cemaden_natal_202005022350,
# funceme_quixeramobim_202005022341
BBOX = {
    "maceio (Cemaden)": (-38.0458905885, -11.773557323, -33.492720927, -7.2871912865),
    "natal (Cemaden)": (-37.5153599255, -8.12964083, -33.001443101, -3.643214165),
    "quixeramobim (Funceme)": (-42.9080148, -8.6174308, -35.6802096, -1.4595304),
}
dlon = lambda km: km / (111.32 * math.cos(math.radians(8.12)))
PONTOS = {"Ibura": (-8.12, -34.94), "50 km a leste": (-8.12, -34.94 + dlon(50)), "100 km a leste": (-8.12, -34.94 + dlon(100))}


def haversine(lat1, lon1, lat2, lon2):
    p1, p2 = math.radians(lat1), math.radians(lat2)
    a = math.sin((p2 - p1) / 2) ** 2 + math.cos(p1) * math.cos(p2) * math.sin(math.radians(lon2 - lon1) / 2) ** 2
    return 2 * R * math.asin(math.sqrt(a))


def altura(r_km, el_graus):
    return math.sqrt(r_km ** 2 + KA ** 2 + 2 * r_km * KA * math.sin(math.radians(el_graus))) - KA


def main():
    print(f"Terra 4/3 (k·a = {KA:.1f} km); elevação {EL}°, largura {LARGURA}°; alturas acima da antena\n")
    print("| Radar | Ponto | Distância (km) | Base (km) | Centro (km) | Topo (km) | Dentro do alcance? |")
    print("|---|---|---:|---:|---:|---:|---|")
    for nome, (w, s, e, n) in BBOX.items():
        lat, lon, alcance = (s + n) / 2, (w + e) / 2, (n - s) / 2 * 111.32
        for p, (plat, plon) in PONTOS.items():
            d = haversine(lat, lon, plat, plon)
            print(f"| {nome} ({lat:.3f}; {lon:.3f}; alcance ≈ {alcance:.0f} km) | {p} | {d:.0f} | "
                  f"{altura(d, EL - LARGURA / 2):.1f} | {altura(d, EL):.1f} | {altura(d, EL + LARGURA / 2):.1f} | "
                  f"{'sim' if d <= alcance else 'não'} |")


if __name__ == "__main__":
    main()
