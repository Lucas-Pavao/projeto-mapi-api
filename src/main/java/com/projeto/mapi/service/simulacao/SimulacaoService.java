package com.projeto.mapi.service.simulacao;

import com.projeto.mapi.dto.SimulacaoDTO;

import java.util.List;

/**
 * Reprodução de eventos reais no mapa (ADR 0034): passa a chuva medida de um dia passado pelo mesmo alerta único, em tempo
 * simulado, sem gravar nada nas tabelas do alerta, da validação nem do relatório semanal. Uma sessão por vez.
 */
public interface SimulacaoService {

    List<SimulacaoDTO.Evento> eventos();

    SimulacaoDTO.Estado iniciar(SimulacaoDTO.Pedido pedido);

    SimulacaoDTO.Estado parar();

    SimulacaoDTO.Estado estado();
}
