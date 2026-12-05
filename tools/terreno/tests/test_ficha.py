"""Ficha do lugar (onda 19, etapa 1; docs/FICHA-DO-LUGAR.md). Rodar: tools/terreno/run.sh testes"""
import os
import sys

import numpy as np
import pytest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
import ficha as F  # noqa: E402

LESTE, SUL = 2, 8


def test_nome_de_canal_sem_acento_e_traco():
    assert F.norm_nome("Canal Derby–Tacaruna") == F.norm_nome("Canal Derby Tacaruna") == "canal derby tacaruna"
    assert F.norm_nome("Canal Cabeceira do Aeroporto / Av. Recife") == "canal cabeceira do aeroporto av recife"
    assert F.norm_nome(None) == ""


def test_rua_menos_preamar_usa_delta_e_preamar_media():
    assert F.rua_menos_preamar(1.31) == pytest.approx(1.31 + 0.821 - 2.082)
    assert F.rua_menos_preamar(None) is None


def test_exutorio_prefere_celula_na_via_com_mais_area():
    acc = np.array([[1.0, 50.0, 3.0], [2.0, 9.0, 80.0]])
    dist_ponto = np.zeros_like(acc)
    dist_via = np.array([[1.0, 30.0, 1.0], [1.0, 1.0, 1.0]])   # a de 50 está longe da via
    (i, j), motivo = F.exutorio_regra_c(acc, dist_ponto, dist_via, np.ones_like(acc, bool))
    assert (i, j) == (1, 2) and motivo is None


def test_exutorio_sem_via_cai_no_snap_de_10_m():
    acc = np.array([[1.0, 50.0]])
    dist_ponto = np.array([[5.0, 15.0]])
    (i, j), motivo = F.exutorio_regra_c(acc, dist_ponto, np.full_like(acc, np.inf), np.ones_like(acc, bool))
    assert (i, j) == (0, 0) and motivo == "SNAP_10M_SEM_VIA"


def test_bacia_pega_so_quem_escoa_para_o_alvo():
    ptr = np.full((3, 4), LESTE)
    ptr[:, 3] = 0                       # última coluna é saída
    m = F.bacia(ptr, (1, 2))
    assert m.tolist() == [[False] * 4, [True, True, True, False], [False] * 4]


def test_volume_abaixo_do_nivel_so_na_mascara():
    dem = np.array([[1.0, 1.1], [1.3, F.ND]])
    m = np.array([[True, True], [True, True]])
    assert F.volume_ate(1.2, dem, m, area_celula_m2=4.0) == pytest.approx((0.2 + 0.1) * 4.0)


def test_caminho_ate_rede_conta_passos():
    ptr = np.full((5, 1), SUL)
    acc = np.array([[1.0], [2.0], [3.0], [600.0], [700.0]])
    cel, comp = F.caminho_ate_rede(ptr, acc, (0, 0), 500.0, 2.0, 5000.0)
    assert cel == (3, 0) and comp == pytest.approx(6.0)


def test_caminho_sem_rede_devolve_none():
    ptr = np.full((3, 1), SUL); ptr[2, 0] = 0
    cel, _ = F.caminho_ate_rede(ptr, np.zeros((3, 1)), (0, 0), 500.0, 2.0, 5000.0)
    assert cel is None


def test_bocas_de_lobo_e_sem_cadastro():
    bls = np.array([[0.0, 50.0], [0.0, 400.0]])
    assert F.conta_bl(0.0, 0.0, bls, 100.0, 500.0) == (1, None)
    assert F.conta_bl(0.0, 2000.0, bls, 100.0, 500.0) == (None, "SEM_CADASTRO_MI")


def test_bomba_so_com_canal_da_tabela_e_perto():
    tab = {F.norm_nome("Canal Derby–Tacaruna")}
    assert F.bomba_comporta("Canal Derby Tacaruna", 40.0, tab) == "SIM"
    assert F.bomba_comporta("Canal Derby Tacaruna", 400.0, tab) == "SEM_INFORMACAO"
    assert F.bomba_comporta("Canal do Jordão", 10.0, tab) == "SEM_INFORMACAO"


def test_distancia_a_segmentos_e_projecao():
    d, k, proj = F.dist_ponto_segmentos(1.0, 2.0, [(0.0, 0.0, 10.0, 0.0), (0.0, 5.0, 10.0, 5.0)])
    assert d == pytest.approx(2.0) and k == 0 and proj == (1.0, 0.0)


def test_emenda1_exutorio_nao_cai_no_canal():
    acc = np.array([[900.0, 40.0]])                  # a célula de 900 é o canal ao lado da rua
    (i, j), motivo = F.exutorio_regra_c(acc, np.zeros_like(acc), np.zeros_like(acc), np.ones_like(acc, bool),
                                        dist_canal=np.array([[1.0, 8.0]]))
    assert (i, j) == (0, 1) and motivo is None


def test_emenda2_trava_da_area():
    assert F.trava_area(781276.0, 11000.0) is True
    assert F.trava_area(30384.0, 29000.0) is False
    assert F.trava_area(None, 5.0) is False
