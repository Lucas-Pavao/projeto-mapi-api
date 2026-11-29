"""Captação a montante por ponto (onda 16, Fase 13; docs/PRE-REGISTRO-FISICA-CANAIS.md, regra A).

Junta a saída do container (tools/terreno/captacao.py: bacia da regra (c) e bacia de cada boca de lobo a montante) com a
capacidade de cada boca (vertedor do HEC-22, a mesma `entrada(1)` da capacidade efetiva) e a do cano do ponto
(capacidade_efetiva.json). Uso:

    python3 -I scripts/capacidade-galeria/captacao_montante.py <captacao.json do container> <capacidade_efetiva.json> <saída>
"""
import hashlib
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import capacidade_efetiva as CE  # noqa: E402


def com_capacidade(bocas: list[dict]) -> list[dict]:
    lo, hi = CE.entrada(1)
    return [{**b, "q_min_m3s": round(lo, 6), "q_max_m3s": round(hi, 6)} for b in bocas]


def main(entrada: Path, capacidade: Path, saida: Path) -> None:
    cx = json.loads(entrada.read_text(encoding="utf-8"))
    cap = json.loads(capacidade.read_text(encoding="utf-8"))["pontos"]
    pontos = {}
    for slug, p in cx["pontos"].items():
        cano = (cap.get(slug, {}).get("componentes", {}) or {}).get("cano")
        pontos[slug] = {"area_qualquer_via_m2": p["area_qualquer_via_m2"], "bocas": com_capacidade(p["bocas"]),
                        "bocas_da_entrada_excluidas": p["bocas_excluidas"],
                        "cano_q_min_m3s": cano["q_min_m3s"] if cano else None,
                        "cano_q_max_m3s": cano["q_max_m3s"] if cano else None,
                        "motivo": p.get("motivo")}
    h = lambda f: hashlib.sha256(f.read_bytes()).hexdigest()
    out = {"pre_registro": "projeto-mapi-api/docs/PRE-REGISTRO-FISICA-CANAIS.md (regra A)", "pontos": pontos,
           "params": cx.get("params"), "hashes": {"captacao_container": h(entrada), "capacidade_efetiva": h(capacidade)}}
    saida.write_text(json.dumps(out, indent=1, ensure_ascii=False), encoding="utf-8")


if __name__ == "__main__":
    main(Path(sys.argv[1]), Path(sys.argv[2]), Path(sys.argv[3]))
