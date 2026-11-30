package com.projeto.mapi.controller;

import com.projeto.mapi.dto.SimulacaoDTO;
import com.projeto.mapi.service.simulacao.SimulacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Reprodução de eventos reais no mapa (ADR 0034). Papel ADMIN (rota em /api/admin). Passa a chuva medida de um dia
 * passado pelo mesmo alerta único, em tempo simulado; nada é gravado nem entra na validação.
 */
@RestController
@RequestMapping("/api/admin/simulacao")
@RequiredArgsConstructor
@Tag(name = "Simulação", description = "Reprodução de eventos reais (chuva medida de dias com e sem relato de alagamento)")
public class SimulacaoController {

    private final SimulacaoService service;

    @GetMapping("/eventos")
    @Operation(summary = "Catálogo de dias reais para reproduzir",
            description = "COM_RELATO: relato da Defesa Civil a até 2 km de um ponto (dias de calibração). SEM_RELATO: 15 a 40 mm "
                    + "medidos no ponto, série completa, sem relato a até 2 km (regra dos controles negativos). REPRISE: os 5 "
                    + "eventos da reprise de 17/11. Chuva em mm, da PED do Cemaden.")
    public List<SimulacaoDTO.Evento> eventos() {
        return service.eventos();
    }

    @GetMapping
    @Operation(summary = "Estado da reprodução: instante simulado, pontos e sensores no formato do mapa")
    public SimulacaoDTO.Estado estado() {
        return service.estado();
    }

    @PostMapping
    @Operation(summary = "Começa a reproduzir um evento do catálogo (eventoId) ou uma janela livre (inicio e fim, até 36 h)",
            description = "Um passo de 10 min simulados a cada passoSegundos (1 a 30; padrão 2). Uma sessão por vez: começar outra "
                    + "para a anterior.")
    @ApiResponse(responseCode = "200", description = "sessão iniciada")
    @ApiResponse(responseCode = "400", description = "pedido inválido")
    @ApiResponse(responseCode = "404", description = "evento fora do catálogo")
    public SimulacaoDTO.Estado iniciar(@RequestBody SimulacaoDTO.Pedido pedido) {
        return service.iniciar(pedido);
    }

    @DeleteMapping
    @Operation(summary = "Para a reprodução; o mapa volta ao ao vivo")
    public SimulacaoDTO.Estado parar() {
        return service.parar();
    }
}
