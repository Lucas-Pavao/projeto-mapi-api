package com.projeto.mapi.service.relatorio;

import com.projeto.mapi.controller.RelatorioController;
import com.projeto.mapi.exception.ResourceNotFoundException;
import com.projeto.mapi.service.relatorio.impl.RelatorioClientImpl;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class RelatorioClientImplTest {

    private RelatorioClientImpl client(MockRestServiceServer[] srv) {
        RestClient.Builder b = RestClient.builder().baseUrl("http://ia");
        srv[0] = MockRestServiceServer.bindTo(b).build();
        return new RelatorioClientImpl(b.build());
    }

    @Test
    void baixaDatasetComTipoENomeDaIa() {
        MockRestServiceServer[] s = new MockRestServiceServer[1];
        RelatorioClientImpl c = client(s);
        HttpHeaders h = new HttpHeaders();
        h.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"dataset_replicavel.csv\"");
        s[0].expect(requestTo("http://ia/v1/datasets/replicavel_ponto_dia"))
                .andRespond(withSuccess("slug,dia\n", MediaType.parseMediaType("text/csv")).headers(h));
        RelatorioClient.Arquivo a = c.dataset("replicavel_ponto_dia");
        assertThat(new String(a.bytes())).startsWith("slug,dia");
        assertThat(a.nomeArquivo()).isEqualTo("dataset_replicavel.csv");
        assertThat(a.contentType()).startsWith("text/csv");
    }

    @Test
    void notFoundDaIaViraNotFound() {
        MockRestServiceServer[] s = new MockRestServiceServer[1];
        RelatorioClientImpl c = client(s);
        s[0].expect(requestTo("http://ia/v1/relatorios/nao_existe")).andRespond(withStatus(HttpStatus.NOT_FOUND));
        assertThatThrownBy(() -> c.relatorio("nao_existe")).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void nomeComCaminhoNemChegaNaIa() {
        MockRestServiceServer[] s = new MockRestServiceServer[1];
        RelatorioClientImpl c = client(s);
        assertThatThrownBy(() -> c.dataset("../main.py")).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> c.arquivoRelatorio("replicavel", "a/b")).isInstanceOf(ResourceNotFoundException.class);
        s[0].verify();
    }

    @Test
    void controllerESoParaAdmin() {
        PreAuthorize p = RelatorioController.class.getAnnotation(PreAuthorize.class);
        assertThat(p).isNotNull();
        assertThat(p.value()).isEqualTo("hasAuthority('ADMIN')");
    }
}
