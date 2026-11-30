"""Drenagem a jusante pelo MDT (onda 16, Fase 14; docs/PRE-REGISTRO-BALDE-GENERICO.md, seção 3). Rodar: tools/terreno/run.sh testes"""
import math
import os
import sys

import numpy as np
import pytest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
import generico as G  # noqa: E402

LESTE, SUDESTE = 2, 4   # códigos do D8Pointer do Whitebox (terreno.WBT_DIR)


def test_caminho_para_na_primeira_celula_com_area():
    ptr = np.full((1, 6), LESTE)
    acc = np.array([[4.0, 8.0, 12.0, 600.0, 900.0, 1000.0]])
    r = G.caminho_a_jusante(ptr, acc, (0, 0), a_rede_m2=500.0, res_m=2.0, max_m=2000.0)
    assert r["celula"] == (0, 3) and r["comprimento_m"] == pytest.approx(6.0) and r["motivo"] is None


def test_caminho_diagonal_conta_raiz_de_dois():
    ptr = np.full((5, 5), SUDESTE)
    acc = np.zeros((5, 5)); acc[3, 3] = 1000.0
    r = G.caminho_a_jusante(ptr, acc, (0, 0), a_rede_m2=500.0, res_m=2.0, max_m=2000.0)
    assert r["celula"] == (3, 3) and r["comprimento_m"] == pytest.approx(3 * 2 * math.sqrt(2))


def test_caminho_sem_saida_antes_da_area():
    ptr = np.full((1, 6), LESTE); ptr[0, 2] = 0
    acc = np.array([[4.0, 8.0, 12.0, 600.0, 900.0, 1000.0]])
    r = G.caminho_a_jusante(ptr, acc, (0, 0), a_rede_m2=500.0, res_m=2.0, max_m=2000.0)
    assert r["celula"] is None and r["motivo"] == "SEM_DRENAGEM"


def test_caminho_sai_da_grade_antes_da_area():
    ptr = np.full((1, 3), LESTE)
    acc = np.array([[4.0, 8.0, 12.0]])
    r = G.caminho_a_jusante(ptr, acc, (0, 0), a_rede_m2=500.0, res_m=2.0, max_m=2000.0)
    assert r["celula"] is None and r["motivo"] == "SEM_DRENAGEM"


def test_caminho_passa_do_limite():
    ptr = np.full((1, 6), LESTE)
    acc = np.array([[4.0, 8.0, 12.0, 16.0, 900.0, 1000.0]])
    r = G.caminho_a_jusante(ptr, acc, (0, 0), a_rede_m2=500.0, res_m=2.0, max_m=5.0)
    assert r["celula"] is None and r["motivo"] == "SEM_DRENAGEM"


def test_ponto_ja_na_drenagem():
    ptr = np.full((1, 3), LESTE)
    acc = np.array([[700.0, 800.0, 900.0]])
    r = G.caminho_a_jusante(ptr, acc, (0, 0), a_rede_m2=500.0, res_m=2.0, max_m=2000.0)
    assert r["celula"] == (0, 0) and r["comprimento_m"] == 0.0


SLUGS = ("A", "B", "C", "D")


def _dist(**por_a):
    return {a: dict(zip(SLUGS, v)) for a, v in por_a.items()}


def test_escolhe_a_rede_proposto_quando_passa():
    d = {0.5: dict(zip(SLUGS, (10.0, 20.0, 30.0, 400.0))), 1.0: dict(zip(SLUGS, (1.0, 1.0, 1.0, 1.0)))}
    assert G.escolhe_a_rede(d, limite_m=50.0, minimo=3, proposto=0.5) == 0.5


def test_escolhe_a_rede_melhor_quando_proposto_falha():
    d = {0.5: dict(zip(SLUGS, (10.0, 20.0, 300.0, 400.0))), 1.0: dict(zip(SLUGS, (1.0, 1.0, 1.0, 1.0)))}
    assert G.escolhe_a_rede(d, limite_m=50.0, minimo=3, proposto=0.5) == 1.0


def test_escolhe_a_rede_empate_mais_perto_do_proposto_depois_o_maior():
    d = {0.1: dict(zip(SLUGS, (1.0, 1.0, 1.0, 99.0))), 0.25: dict(zip(SLUGS, (1.0, 1.0, 1.0, 99.0))),
         0.5: dict(zip(SLUGS, (1.0, 1.0, 99.0, 99.0))), 1.0: dict(zip(SLUGS, (1.0, 1.0, 1.0, 99.0)))}
    assert G.escolhe_a_rede(d, limite_m=50.0, minimo=3, proposto=0.5) == 1.0


def test_distancia_ausente_conta_como_falha():
    d = {0.5: dict(zip(SLUGS, (10.0, 20.0, None, None))), 1.0: dict(zip(SLUGS, (1.0, 1.0, 1.0, None)))}
    assert G.escolhe_a_rede(d, limite_m=50.0, minimo=3, proposto=0.5) == 1.0


def test_dist_ponto_linhas():
    linhas = [[(0.0, 0.0), (2.0, 0.0)]]
    assert G.dist_ponto_linhas(0.0, 1.0, linhas) == pytest.approx(1.0)
    assert G.dist_ponto_linhas(3.0, 0.0, linhas) == pytest.approx(1.0)
    assert G.dist_ponto_linhas(0.0, 0.0, []) is None


def test_alcanca_marca_a_bacia():
    par = np.array([1, 2, -1, 2, -1])
    assert G.alcanca(par, 2).tolist() == [True, True, True, True, False]


def test_cota_rua_mediana_no_raio():
    arr = np.full((9, 9), 5.0)
    arr[4, 4], arr[4, 5], arr[3, 4] = 1.0, 2.0, G.ND   # centro em (4, 4); o nodata fica fora
    gt = (0.0, 1.0, 0.0, 9.0, 0.0, -1.0)               # centro do pixel (4, 4) = (4,5; 4,5)
    v = G.cota_rua(arr, gt, 4.5, 4.5, raio=1.0)        # (4,4)=1, (4,5)=2, (5,4)=5, (4,3)=5; (3,4) nodata
    assert v == pytest.approx(3.5)
    assert G.cota_rua(np.full((3, 3), G.ND), gt, 1.5, 7.5, raio=1.0) is None
