"""Captação a montante (onda 16, Fase 13; docs/PRE-REGISTRO-FISICA-CANAIS.md, regra A). Rodar: tools/terreno/run.sh testes"""
import os, sys
import numpy as np

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
import captacao as CP  # noqa: E402


def test_rotula_primeira_boca():
    # 0 -> 1 (boca 7) -> 2 -> 3 (exutório do ponto); 4 -> 3; 5 -> 1; 6 fora da bacia do ponto
    par = np.array([1, 2, 3, -1, 3, 1, -1])
    alvo = np.array([-1, 7, -1, -1, -1, -1, -1])
    bacia = np.array([1, 1, 1, 1, 1, 1, 0], bool)
    lab = CP.rotula_primeira_boca(par, alvo, bacia)
    assert lab.tolist() == [7, 7, -1, -1, -1, 7, -2]


def test_bocas_da_entrada_ficam_fora():
    bocas = [(10.0, 10.0, 3600), (20.0, 20.0, 9999)]
    assert [b[2] for b in CP.bocas_a_montante(bocas, excluir={3600})] == [9999]
