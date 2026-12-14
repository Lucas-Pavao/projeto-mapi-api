package com.projeto.mapi.controller;

import com.projeto.mapi.dto.RainEventSummaryTableDTO;
import com.projeto.mapi.dto.RainEventTableDTO;
import com.projeto.mapi.dto.RainTableDTO;
import com.projeto.mapi.exception.InvalidRequestException;
import com.projeto.mapi.service.analise.RainEventClassifier;
import com.projeto.mapi.service.analise.RainEventParams;
import com.projeto.mapi.service.analise.RainEventService;
import com.projeto.mapi.service.analise.RainTableParams;
import com.projeto.mapi.service.analise.RainTableService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Locale;

/**
 * Tabela de eventos de chuva por ponto crítico e resumo por tipo (ADR 0017, {@code docs/EVENTOS-DE-CHUVA.md}).
 * Insumo do modelo estocástico da galeria como sistema reparável. Só leitura.
 */
@RestController
@RequestMapping("/api/analise/eventos-chuva")
@RequiredArgsConstructor
@Tag(name = "Análise", description = "Eventos de chuva extraídos da série consolidada (ADR 0017)")
public class RainEventController {

    private static final String HEADER = "X-Dataset-Id";
    private static final String CSV = "text/csv";

    private final RainEventService service;
    private final RainTableService tableService;

    @GetMapping
    @PreAuthorize("hasAuthority('USER')")
    @Operation(summary = "Tabela de eventos de chuva (uma linha por evento)",
            description = "Detecta eventos na grade horária (hora rotulada pelo fim, UTC) da fonte escolhida. "
                    + "format=json devolve {manifest, events}; format=csv devolve o CSV. Nos dois, X-Dataset-Id = "
                    + "SHA-256 do CSV, que também é manifest.datasetId. A coluna ckanOccurrenceSameDay é só para "
                    + "validação: não calibrar parâmetro olhando para ela.")
    @ApiResponse(responseCode = "200", description = "OK",
            headers = @Header(name = HEADER, description = "SHA-256 do CSV (identidade do dataset)"),
            content = {@Content(mediaType = "application/json", schema = @Schema(implementation = RainEventTableDTO.class)),
                    @Content(mediaType = CSV, schema = @Schema(type = "string"))})
    @ApiResponse(responseCode = "400", description = "Parâmetro inválido", content = @Content)
    @ApiResponse(responseCode = "403", description = "Sem autenticação ou sem perfil", content = @Content)
    @ApiResponse(responseCode = "404", description = "Ponto inexistente", content = @Content)
    public ResponseEntity<?> events(
            @Parameter(description = "Slug do ponto crítico ou 'all'", required = true) @RequestParam String slug,
            @Parameter(description = "Início da janela, instante UTC", required = true) @RequestParam Instant from,
            @Parameter(description = "Fim da janela, instante UTC", required = true) @RequestParam Instant to,
            @Parameter(description = "ANA, CEMADEN, CEMADEN_PED (série do ponto, ADR 0022) ou OPEN_METEO_ARCHIVE") @RequestParam(defaultValue = "ANA") String source,
            @RequestParam(defaultValue = "" + RainEventParams.DEFAULT_DRY_GAP_HOURS) int dryGapHours,
            @RequestParam(defaultValue = "" + RainEventParams.DEFAULT_MIN_EVENT_MM) double minEventMm,
            @Parameter(description = "IDF ou METEOROLOGICA") @RequestParam(defaultValue = "IDF") String classification,
            @RequestParam(defaultValue = "" + RainEventParams.DEFAULT_IDF_THRESHOLD_MM_H) double idfThresholdMmH,
            @Parameter(description = "Capacidade de projeto em chuva equivalente (mm/h); padrão TR 5 anos, 60 min")
            @RequestParam(defaultValue = "" + RainEventParams.DEFAULT_CAPACITY_MM_H) double capacityMmH,
            @Parameter(description = "Coeficiente de escoamento C")
            @RequestParam(defaultValue = "" + RainEventParams.DEFAULT_RUNOFF_COEFFICIENT) double runoffCoefficient,
            @Parameter(description = "Soleira no referencial da maré (NR DHN, m); sem valor = coluna vazia")
            @RequestParam(required = false) Double tideSillM,
            @Parameter(description = "Amplitude diária a partir da qual a maré é de sizígia (m)")
            @RequestParam(defaultValue = "" + RainEventParams.DEFAULT_SPRING_RANGE_M) double springRangeM,
            @Parameter(description = "json ou csv") @RequestParam(defaultValue = "json") String format) {
        var params = params(slug, from, to, source, dryGapHours, minEventMm, classification, idfThresholdMmH,
                capacityMmH, runoffCoefficient, tideSillM, springRangeM);
        var result = service.events(params);
        return respond(format, result.table().manifest().datasetId(), result.csv(), result.table(),
                "eventos_chuva_" + slug + "_" + params.source().name() + ".csv");
    }

    @GetMapping("/resumo")
    @PreAuthorize("hasAuthority('USER')")
    @Operation(summary = "Resumo dos eventos de chuva por tipo (FRACA, MEDIA, FORTE, TOTAL) e ponto",
            description = "Mesmos parâmetros da tabela. Eventos truncados ficam de fora; count inclui eventos com "
                    + "lacuna e countWithoutGap os exclui. X-Dataset-Id = SHA-256 do CSV do resumo.")
    @ApiResponse(responseCode = "200", description = "OK",
            headers = @Header(name = HEADER, description = "SHA-256 do CSV do resumo"),
            content = {@Content(mediaType = "application/json",
                    schema = @Schema(implementation = RainEventSummaryTableDTO.class)),
                    @Content(mediaType = CSV, schema = @Schema(type = "string"))})
    @ApiResponse(responseCode = "400", description = "Parâmetro inválido", content = @Content)
    @ApiResponse(responseCode = "403", description = "Sem autenticação ou sem perfil", content = @Content)
    @ApiResponse(responseCode = "404", description = "Ponto inexistente", content = @Content)
    public ResponseEntity<?> summary(
            @RequestParam String slug, @RequestParam Instant from, @RequestParam Instant to,
            @RequestParam(defaultValue = "ANA") String source,
            @RequestParam(defaultValue = "" + RainEventParams.DEFAULT_DRY_GAP_HOURS) int dryGapHours,
            @RequestParam(defaultValue = "" + RainEventParams.DEFAULT_MIN_EVENT_MM) double minEventMm,
            @RequestParam(defaultValue = "IDF") String classification,
            @RequestParam(defaultValue = "" + RainEventParams.DEFAULT_IDF_THRESHOLD_MM_H) double idfThresholdMmH,
            @RequestParam(defaultValue = "" + RainEventParams.DEFAULT_CAPACITY_MM_H) double capacityMmH,
            @RequestParam(defaultValue = "" + RainEventParams.DEFAULT_RUNOFF_COEFFICIENT) double runoffCoefficient,
            @RequestParam(required = false) Double tideSillM,
            @RequestParam(defaultValue = "" + RainEventParams.DEFAULT_SPRING_RANGE_M) double springRangeM,
            @RequestParam(defaultValue = "json") String format) {
        var params = params(slug, from, to, source, dryGapHours, minEventMm, classification, idfThresholdMmH,
                capacityMmH, runoffCoefficient, tideSillM, springRangeM);
        var result = service.summary(params);
        return respond(format, result.table().manifest().datasetId(), result.csv(), result.table(),
                "eventos_chuva_resumo_" + slug + "_" + params.source().name() + ".csv");
    }

    @GetMapping("/tabela")
    @PreAuthorize("hasAuthority('USER')")
    @Operation(summary = "Tabela de 5 anos da chuva do ponto (onda 21)",
            description = "Seções: cobertura, classes, transicoes, eventos, acumulado, proximas4h, dias, sazonalidade "
                    + "ou tudo. Série do ponto (CEMADEN_PED_MP, padrão, ou CEMADEN_PED) e série de 10 min do mesmo "
                    + "método. Sem coluna de rótulo. format=csv só com uma seção. X-Dataset-Id = SHA-256 do CSV da "
                    + "seção ou, com secao=tudo, dos CSVs juntos na ordem fixa. Sem from/to: os 5 anos que terminam na "
                    + "última hora completa. Y (padrão 80 mm) é descritivo, não decisão.")
    @ApiResponse(responseCode = "200", description = "OK",
            headers = @Header(name = HEADER, description = "SHA-256 do CSV (identidade do dataset)"),
            content = {@Content(mediaType = "application/json", schema = @Schema(implementation = RainTableDTO.class)),
                    @Content(mediaType = CSV, schema = @Schema(type = "string"))})
    @ApiResponse(responseCode = "400", description = "Parâmetro inválido", content = @Content)
    @ApiResponse(responseCode = "403", description = "Sem autenticação ou sem perfil", content = @Content)
    @ApiResponse(responseCode = "404", description = "Ponto inexistente", content = @Content)
    public ResponseEntity<?> table(
            @Parameter(description = "Slug do ponto crítico ou 'all'", required = true) @RequestParam String slug,
            @Parameter(description = "Início, instante UTC; padrão: 5 anos antes de to") @RequestParam(required = false) Instant from,
            @Parameter(description = "Fim, instante UTC; padrão: fim da última hora completa") @RequestParam(required = false) Instant to,
            @Parameter(description = "CEMADEN_PED_MP (estação válida mais próxima, ADR 0037) ou CEMADEN_PED (maior valor, ADR 0022)")
            @RequestParam(defaultValue = "CEMADEN_PED_MP") String source,
            @Parameter(description = "Intervalo seco do evento (h); padrão do ADR 0017 até a decisão da onda 21")
            @RequestParam(defaultValue = "" + RainEventParams.DEFAULT_DRY_GAP_HOURS) int dryGapHours,
            @RequestParam(defaultValue = "" + RainEventParams.DEFAULT_MIN_EVENT_MM) double minEventMm,
            @Parameter(description = "Cortes das classes seco|fraca|média|forte, mm/h (ADR 0017)")
            @RequestParam(defaultValue = "0.2,5.03,25.15") String classCuts,
            @Parameter(description = "Acumulados X do evento, mm") @RequestParam(defaultValue = "20,30,40,50,60") String accumulated,
            @Parameter(description = "Alvo Y do acumulado, mm (descritivo)") @RequestParam(defaultValue = "80") double target,
            @Parameter(description = "cobertura, classes, transicoes, eventos, acumulado, proximas4h, dias, sazonalidade ou tudo")
            @RequestParam(defaultValue = "tudo") String secao,
            @Parameter(description = "json ou csv (csv só com uma seção)") @RequestParam(defaultValue = "json") String format) {
        Instant end = to != null ? to : Instant.now().truncatedTo(ChronoUnit.HOURS);
        Instant start = from != null ? from : end.atOffset(ZoneOffset.UTC).minusYears(5).toInstant();
        RainTableParams.Section section;
        try {
            section = RainTableParams.Section.parse(secao);
        } catch (IllegalArgumentException ex) {
            throw new InvalidRequestException("secao inválida: " + secao);
        }
        double[] cuts = numbers(classCuts, "classCuts");
        var params = new RainTableParams(slug, start, end, parse(RainEventParams.RainSource.class, source, "source"),
                dryGapHours, minEventMm, cuts, Arrays.stream(numbers(accumulated, "accumulated")).boxed().toList(),
                target, section, format);
        var result = tableService.table(params);
        String csv = result.csv() != null ? result.csv() : "";
        return respond(format, result.table().manifest().datasetId(), csv, result.table(),
                "tabela_chuva_" + slug + "_" + section.label() + ".csv");
    }

    private static double[] numbers(String s, String name) {
        try {
            return Arrays.stream(s.split(",")).map(String::trim).filter(x -> !x.isEmpty()).mapToDouble(Double::parseDouble)
                    .toArray();
        } catch (NumberFormatException ex) {
            throw new InvalidRequestException(name + " inválido: " + s);
        }
    }

    private static RainEventParams params(String slug, Instant from, Instant to, String source, int dryGapHours,
                                          double minEventMm, String classification, double idf, double capacity,
                                          double c, Double sill, double springRange) {
        return new RainEventParams(slug, from, to, parse(RainEventParams.RainSource.class, source, "source"),
                dryGapHours, minEventMm, parse(RainEventClassifier.Classification.class, classification, "classification"),
                idf, capacity, c, sill, springRange);
    }

    private static <E extends Enum<E>> E parse(Class<E> type, String value, String name) {
        try {
            return Enum.valueOf(type, value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new InvalidRequestException(name + " inválido: " + value);
        }
    }

    private static ResponseEntity<?> respond(String format, String datasetId, String csv, Object json, String filename) {
        switch (format.toLowerCase(Locale.ROOT)) {
            case "csv" -> {
                return ResponseEntity.ok()
                        .header(HEADER, datasetId)
                        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename)
                        .contentType(MediaType.parseMediaType(CSV))
                        .body(csv);
            }
            case "json" -> {
                return ResponseEntity.ok().header(HEADER, datasetId).contentType(MediaType.APPLICATION_JSON).body(json);
            }
            default -> throw new InvalidRequestException("format deve ser json ou csv");
        }
    }
}
