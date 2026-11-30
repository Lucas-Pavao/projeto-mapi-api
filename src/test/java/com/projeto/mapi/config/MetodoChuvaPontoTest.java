package com.projeto.mapi.config;

import com.projeto.mapi.service.alerta.PointRain10MinComposer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.BindException;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.FileSystemResource;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Método da chuva do ponto (Fase 15, ADR 0037): o padrão é o de hoje (MAXIMO) e valor inválido não sobe. */
class MetodoChuvaPontoTest {

    static AlertaProperties.Rain bind(Map<String, String> m) {
        return new Binder(new MapConfigurationPropertySource(m)).bind("mapi.alerta.rain", AlertaProperties.Rain.class).get();
    }

    @Test
    void padraoEMaximo() {
        assertThat(new AlertaProperties().getRain().getMetodoChuvaPonto()).isEqualTo(PointRain10MinComposer.Metodo.MAXIMO);
    }

    @Test
    void producaoUsaAMaisProxima() throws Exception {
        List<PropertySource<?>> s = new YamlPropertySourceLoader().load("main", new FileSystemResource("src/main/resources/application.yml"));
        StandardEnvironment env = new StandardEnvironment();
        s.forEach(env.getPropertySources()::addLast);
        AlertaProperties.Rain r = Binder.get(env).bind("mapi.alerta.rain", AlertaProperties.Rain.class).get();
        assertThat(r.getMetodoChuvaPonto()).isEqualTo(PointRain10MinComposer.Metodo.MAIS_PROXIMA);   // ADR 0037 aprovado (30/11)
    }

    @Test
    void ligaPelaConfiguracao() {
        assertThat(bind(Map.of("mapi.alerta.rain.metodo-chuva-ponto", "MAIS_PROXIMA")).getMetodoChuvaPonto())
                .isEqualTo(PointRain10MinComposer.Metodo.MAIS_PROXIMA);
    }

    @Test
    void valorInvalidoNaoSobe() {
        assertThatThrownBy(() -> bind(Map.of("mapi.alerta.rain.metodo-chuva-ponto", "MEDIA"))).isInstanceOf(BindException.class);
    }
}
