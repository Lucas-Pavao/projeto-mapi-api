package com.projeto.mapi.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.projeto.mapi.service.relatorio.RelatorioClient;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

/**
 * Relatórios e datasets do MAPi para download (onda 19; pedido do Lucas em 05/12). Só ADMIN. A API repassa à IA, que guarda
 * os relatórios em reports/ e os datasets num catálogo fechado.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Relatórios e datasets", description = "Relatórios da IA (reports/**/RELATORIO.md) e datasets para download (ADMIN)")
@PreAuthorize("hasAuthority('ADMIN')")
public class RelatorioController {

    private final RelatorioClient client;

    @GetMapping("/relatorios")
    @Operation(summary = "Lista os relatórios (nome, título, número de arquivos)")
    public JsonNode relatorios() {
        return client.listaRelatorios();
    }

    @GetMapping("/relatorios/{nome}")
    @Operation(summary = "Um relatório: Markdown e lista de arquivos")
    public JsonNode relatorio(@PathVariable String nome) {
        return client.relatorio(nome);
    }

    @GetMapping("/relatorios/{nome}/arquivos/{arquivo}")
    @Operation(summary = "Baixa um arquivo do relatório (md, json, csv, png, txt)")
    public ResponseEntity<byte[]> arquivo(@PathVariable String nome, @PathVariable String arquivo) {
        return download(client.arquivoRelatorio(nome, arquivo));
    }

    @GetMapping("/datasets")
    @Operation(summary = "Lista os datasets (descrição, linhas, bytes, SHA-256)")
    public JsonNode datasets() {
        return client.listaDatasets();
    }

    @GetMapping("/datasets/{nome}")
    @Operation(summary = "Baixa um dataset")
    public ResponseEntity<byte[]> dataset(@PathVariable String nome) {
        return download(client.dataset(nome));
    }

    private static ResponseEntity<byte[]> download(RelatorioClient.Arquivo a) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(a.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(a.nomeArquivo(), StandardCharsets.UTF_8).build().toString())
                .body(a.bytes());
    }
}
