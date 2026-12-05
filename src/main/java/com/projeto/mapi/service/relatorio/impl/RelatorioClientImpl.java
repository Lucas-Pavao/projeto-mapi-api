package com.projeto.mapi.service.relatorio.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.projeto.mapi.config.ExternalRestClientFactory;
import com.projeto.mapi.exception.ResourceNotFoundException;
import com.projeto.mapi.exception.ServiceUnavailableException;
import com.projeto.mapi.service.relatorio.RelatorioClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.function.Supplier;
import java.util.regex.Pattern;

/** Repassa à IA os pedidos de relatório e dataset. Timeout próprio ("ai-relatorios"): os datasets têm alguns MB. */
@Service
public class RelatorioClientImpl implements RelatorioClient {

    /** Nomes aceitos: os da IA são letras, dígitos, "_", "-", "." e "__"; qualquer outra coisa nem sai daqui. */
    static final Pattern NOME = Pattern.compile("[A-Za-z0-9_.-]{1,120}");

    private final RestClient rest;

    @Autowired
    public RelatorioClientImpl(@Value("${app.ai.api-url:http://localhost:8000}") String aiApiUrl, ExternalRestClientFactory http) {
        this(http.builder("ai-relatorios").baseUrl(aiApiUrl).build());
    }

    public RelatorioClientImpl(RestClient rest) {
        this.rest = rest;
    }

    static String valida(String nome) {
        if (nome == null || !NOME.matcher(nome).matches() || nome.contains("..")) {
            throw new ResourceNotFoundException("Relatório ou dataset não encontrado: " + nome);
        }
        return nome;
    }

    private <T> T chama(Supplier<T> s) {
        try {
            return s.get();
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResourceNotFoundException("Relatório ou dataset não encontrado na IA");
        } catch (RestClientException e) {
            throw new ServiceUnavailableException("IA indisponível para relatórios: " + e.getMessage());
        }
    }

    private Arquivo baixa(String uri, Object... vars) {
        return chama(() -> {
            ResponseEntity<byte[]> r = rest.get().uri(uri, vars).retrieve().toEntity(byte[].class);
            String tipo = r.getHeaders().getContentType() == null ? "application/octet-stream" : r.getHeaders().getContentType().toString();
            String disp = r.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION);
            String nome = disp != null && disp.contains("filename=") ? disp.substring(disp.indexOf("filename=") + 9).replace("\"", "") : "arquivo";
            return new Arquivo(r.getBody() == null ? new byte[0] : r.getBody(), tipo, nome);
        });
    }

    @Override
    public JsonNode listaRelatorios() {
        return chama(() -> rest.get().uri("/v1/relatorios").retrieve().body(JsonNode.class));
    }

    @Override
    public JsonNode relatorio(String nome) {
        return chama(() -> rest.get().uri("/v1/relatorios/{n}", valida(nome)).retrieve().body(JsonNode.class));
    }

    @Override
    public Arquivo arquivoRelatorio(String nome, String arquivo) {
        return baixa("/v1/relatorios/{n}/arquivos/{a}", valida(nome), valida(arquivo));
    }

    @Override
    public JsonNode listaDatasets() {
        return chama(() -> rest.get().uri("/v1/datasets").retrieve().body(JsonNode.class));
    }

    @Override
    public Arquivo dataset(String nome) {
        return baixa("/v1/datasets/{n}", valida(nome));
    }
}
