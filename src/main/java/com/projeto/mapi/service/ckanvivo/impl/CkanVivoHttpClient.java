package com.projeto.mapi.service.ckanvivo.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.projeto.mapi.config.CkanVivoProperties;
import com.projeto.mapi.config.ExternalRestClientFactory;
import com.projeto.mapi.exception.SourceUnavailableException;
import com.projeto.mapi.service.ckanvivo.CkanVivoClient;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

import java.net.URI;
import java.util.Map;

/** resource_show para achar o arquivo e o download (o portal responde 302 para o armazenamento da EMPREL). */
@Component
@RequiredArgsConstructor
public class CkanVivoHttpClient implements CkanVivoClient {

    private static final int MAX_REDIRECTS = 3;

    private final ExternalRestClientFactory restFactory;
    private final CkanVivoProperties props;

    @Override
    public Download fetch(String resourceId) {
        try {
            var api = restFactory.client("ckan", props.getBaseUrl(), Map.of());
            JsonNode r = api.get().uri(u -> u.path("/api/3/action/resource_show").queryParam("id", resourceId).build())
                    .retrieve().body(JsonNode.class);
            if (r == null || !r.path("success").asBoolean(false)) {
                throw new SourceUnavailableException("CKAN resource_show sem sucesso: " + resourceId);
            }
            JsonNode res = r.path("result");
            String url = res.path("url").asText();
            byte[] bytes = download(URI.create(url));
            return new Download(resourceId, res.path("name").asText(null), res.path("last_modified").asText(null), bytes);
        } catch (RestClientException | IllegalArgumentException e) {
            throw new SourceUnavailableException("CKAN dados vivos " + resourceId + ": " + e.getMessage(), e);
        }
    }

    private byte[] download(URI uri) {
        var http = restFactory.builder("ckan").build();
        for (int i = 0; i <= MAX_REDIRECTS; i++) {
            ResponseEntity<byte[]> resp = http.get().uri(uri).retrieve().toEntity(byte[].class);
            if (resp.getStatusCode().is3xxRedirection() && resp.getHeaders().getLocation() != null) {
                uri = uri.resolve(resp.getHeaders().getLocation());
                continue;
            }
            byte[] b = resp.getBody();
            if (b == null) throw new SourceUnavailableException("CKAN dados vivos: corpo vazio em " + uri);
            return b;
        }
        throw new SourceUnavailableException("CKAN dados vivos: redirecionamentos demais em " + uri);
    }
}
