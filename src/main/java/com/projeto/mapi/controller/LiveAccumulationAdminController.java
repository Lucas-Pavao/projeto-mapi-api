package com.projeto.mapi.controller;

import com.projeto.mapi.dto.LiveAccumulationDTO;
import com.projeto.mapi.service.alerta.LiveAccumulationService;
import com.projeto.mapi.service.analise.RainEventParams;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Acumulado do evento de chuva ao vivo, em modo sombra (onda 21, fase 3). Papel ADMIN (prefixo /api/admin). Só leitura. */
@RestController
@RequestMapping("/api/admin/chuva-acumulada")
@RequiredArgsConstructor
@Tag(name = "Administração - Chuva acumulada", description = "Acumulado do evento ao vivo, modo sombra (onda 21)")
public class LiveAccumulationAdminController {

    private final LiveAccumulationService service;

    @GetMapping("/ao-vivo")
    @Operation(summary = "Acumulado do evento em curso por ponto (sombra; não muda o alerta)",
            description = "Por ponto ativo: início do evento, mm somados, horas desde o início, horas faltando e o sinal "
                    + "acumuladoIncompleto (falta hora e nenhuma estação válida a até 5 km cobriu). Hora faltando nunca "
                    + "vira zero. Mesma lógica da tabela de 5 anos (RainTableCalculator), sobre a série de 10 min do alerta.")
    @ApiResponse(responseCode = "200", description = "Estado por ponto")
    @ApiResponse(responseCode = "400", description = "dryGapHours fora de 1 a 24")
    @ApiResponse(responseCode = "403", description = "Sem perfil ADMIN")
    public ResponseEntity<LiveAccumulationDTO> current(
            @Parameter(description = "Intervalo seco do evento (h); padrão do ADR 0017 até a decisão da onda 21")
            @RequestParam(defaultValue = "" + RainEventParams.DEFAULT_DRY_GAP_HOURS) int dryGapHours) {
        return ResponseEntity.ok(service.current(dryGapHours));
    }
}
