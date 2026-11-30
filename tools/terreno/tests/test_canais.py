"""Testes do canal ao lado do ponto (onda 16, Fase 13; docs/PRE-REGISTRO-FISICA-CANAIS.md, regra D).

Rodar dentro do container GDAL: tools/terreno/run.sh testes
"""
import os, sys
import numpy as np
import pytest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
import canais as K  # noqa: E402


def test_curva_corredor():
    arr = np.zeros((3, 3))
    z, v = K.curva_corredor(arr, np.ones((3, 3), bool), base=0.0, passo=0.05, altura=0.10, area_pixel=1.0)
    assert z[:3] == pytest.approx([0.0, 0.05, 0.10])
    assert v[1] == pytest.approx(9 * 0.05)
    assert v[0] == 0.0


def test_curva_corredor_ignora_fora_da_mascara_e_nan():
    arr = np.array([[0.0, np.nan], [0.0, 0.0]])
    m = np.array([[True, True], [True, False]])
    _, v = K.curva_corredor(arr, m, base=0.0, passo=0.05, altura=0.05, area_pixel=4.0)
    assert v[1] == pytest.approx(2 * 0.05 * 4.0)


def test_mascara_corredor():
    gt = (0.0, 1.0, 0.0, 200.0, 0.0, -1.0)        # pixel de 1 m; linha y = 100.5 no meio
    eixos = [[(0.0, 100.5), (200.0, 100.5)]]
    m = K.mascara_corredor(eixos, gt, (200, 200), raio=50.0)
    # linha r tem centro em y = 200 - (r + 0,5): a 49 m do eixo entra, a 51 m não
    assert m[200 - int(100.5 + 49 + 0.5), 10]
    assert not m[200 - int(100.5 + 51 + 0.5), 10]


def test_n_por_revestimento():
    assert K.n_manning("Placa de Concreto", "Bom", "") == (0.015, 0.015)
    assert K.n_manning("Alvenaria de Pedra", "Bom", "") == (0.025, 0.025)
    assert K.n_manning("Sem Revestimento", "Bom", None) == (0.027, 0.027)
    assert K.n_manning("Placa de Concreto", "Ruim", "") == (0.015, 0.050)
    assert K.n_manning("Placa de Concreto", "Bom", "Possui lixo.") == (0.015, 0.050)


def test_sem_secao_desliga():
    assert K.dados_capacidade(None, 13.5, None, -0.0001)["motivo_off"] == "SEM_SECAO"
    d = K.dados_capacidade(2.55, 1.65, None, 0.011)
    assert d["motivo_off"] is None and d["vazao_m3s"] == 2.55
    d = K.dados_capacidade(None, 13.44, 2.88, -0.0001)
    assert d["motivo_off"] is None and d["declividade"] == pytest.approx(0.0001)


def test_grava_rede_rebaixa_so_o_eixo():
    a = np.zeros((10, 10)); a[0, 0] = K.ND
    gt = (0.0, 1.0, 0.0, 10.0, 0.0, -1.0)
    out, n = K.grava_rede(a, gt, [[(0.0, 4.5), (10.0, 4.5)]], prof=10.0)
    assert n == 10 and out[5, 3] == -10.0 and out[2, 3] == 0.0 and out[0, 0] == K.ND


def test_rotula_destino_primeiro_corpo_dagua():
    # 0 -> 1 -> 2 (canal); 3 -> 4 (outro rio); 5 -> saída; 6 -> 4 -> ... (passa pelo rio antes: não conta); 7 nodata
    par = np.array([1, 2, -1, 4, -1, -1, 4, -2])
    canal = np.array([0, 0, 1, 0, 0, 0, 0, 0], bool)
    outra = np.array([0, 0, 0, 0, 1, 0, 0, 0], bool)
    lab = K.rotula_destino(par, canal, outra)
    assert lab.tolist() == [K.CANAL, K.CANAL, K.CANAL, K.OUTRA, K.OUTRA, K.NADA, K.OUTRA, K.NADA]


def test_rotula_destino_canal_dentro_de_outro_nao_conta_o_rio_a_montante():
    # rio 0 -> 1 (rio) -> 2 (canal): a água do rio passou primeiro pelo rio
    par = np.array([1, 2, -1])
    lab = K.rotula_destino(par, np.array([0, 0, 1], bool), np.array([1, 1, 0], bool))
    assert lab.tolist() == [K.OUTRA, K.OUTRA, K.CANAL]


# ---- emenda 4 do pré-registro (bombas com fonte, janela da bacia, nome do canal) ----

def test_le_bombas(tmp_path):
    f = tmp_path / "b.csv"
    f.write_text("slug,canal,n_bombas,bomba_m3s,bomba_pessimista_m3s,fonte_bomba,fonte_comporta\n"
                 "AV_RECIFE_IBURA,Canal X,3,3.0,2.0,\"Preuss (2011, p. 5)\",\n", encoding="utf-8")
    b = K.le_bombas(str(f))
    assert b["AV_RECIFE_IBURA"] == {"n_bombas": 3, "bomba_m3s": 3.0, "bomba_pessimista_m3s": 2.0,
                                    "fonte_bomba": "Preuss (2011, p. 5)", "fonte_comporta": None}
    assert K.le_bombas(str(tmp_path / "nao-existe.csv")) == {}


def test_nome_canal_corrige_revife():
    assert K.nome_canal("Canal Cabeceira do Aeroporto / Av. Revife") == "Canal Cabeceira do Aeroporto / Av. Recife"
    assert K.nome_canal("Canal Derby Tacaruna") == "Canal Derby Tacaruna"
    assert K.nome_canal(None) is None


def test_bacia_com_retentativa_dobra_a_margem_uma_vez():
    chamadas = []

    def calc(buffer_m):
        chamadas.append(buffer_m)
        return {"bacia_toca_borda": True, "area_lateral_m2": buffer_m}

    out = K.bacia_com_retentativa(calc, 2500.0)
    assert chamadas == [2500.0, 5000.0]
    assert out["area_lateral_m2"] == 5000.0 and out["bacia_buffer_m"] == 5000.0
    assert out["bacia_tentativas"] == [{"buffer_m": 2500.0, "area_lateral_m2": 2500.0, "toca_borda": True},
                                       {"buffer_m": 5000.0, "area_lateral_m2": 5000.0, "toca_borda": True}]


def test_bacia_com_retentativa_nao_refaz_sem_tocar():
    chamadas = []

    def calc(buffer_m):
        chamadas.append(buffer_m)
        return {"bacia_toca_borda": False, "area_lateral_m2": 7.0}

    out = K.bacia_com_retentativa(calc, 2500.0)
    assert chamadas == [2500.0] and out["bacia_buffer_m"] == 2500.0 and len(out["bacia_tentativas"]) == 1
