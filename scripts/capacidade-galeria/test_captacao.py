"""Captação a montante e ponta mínima assoreada (onda 16, Fase 13; docs/PRE-REGISTRO-FISICA-CANAIS.md, regras A e C)."""
import sys
from pathlib import Path

import pytest

sys.path.insert(0, str(Path(__file__).parent))
import capacidade_efetiva as CE  # noqa: E402
import captacao_montante as CM  # noqa: E402


def test_cin_sem_cadastro_assoreado():
    out = CE.faixa({}, 82378.0)
    assert out["q_min_m3s"] == pytest.approx(2.0664, abs=1e-4)
    assert out["q_min_assoreado_m3s"] == pytest.approx(2.0664 * CE.fator_assoreado(0.6), abs=1e-4)
    assert CE.fator_assoreado(0.6) == pytest.approx(0.6, abs=0.01)


def test_ponto_com_cano_nao_ganha_assoreado():
    out = CE.faixa({"q_cano_m3s": 0.2, "diametros_m": "0.6", "declividade_m_m": 0.00186}, 40159.0)
    assert out.get("q_min_assoreado_m3s") is None


def test_capacidade_de_cada_boca():
    b = CM.com_capacidade([{"objectid": 1, "area_m2": 500.0}])
    lo, hi = CE.entrada(1)
    assert b[0]["q_min_m3s"] == pytest.approx(lo, abs=1e-6) and b[0]["q_max_m3s"] == pytest.approx(hi, abs=1e-6)
