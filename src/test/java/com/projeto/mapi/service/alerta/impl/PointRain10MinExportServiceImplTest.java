package com.projeto.mapi.service.alerta.impl;

import com.projeto.mapi.config.AlertaProperties;
import com.projeto.mapi.model.FloodPoint;
import com.projeto.mapi.repository.FloodPointRepository;
import com.projeto.mapi.repository.analise.PointRain10MinRepository;
import com.projeto.mapi.repository.analise.PointRain10MinRepository.Block;
import com.projeto.mapi.service.alerta.PointRain10MinComposer;
import org.junit.jupiter.api.Test;

import java.io.StringWriter;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Exportação da série de 10 min com o método da chuva do ponto (Fase 15, ADR 0037). */
class PointRain10MinExportServiceImplTest {

    static final Instant T0 = Instant.parse("2023-02-06T12:00:00Z");

    static Block ped(String id, double km, double mm) {
        return new Block(id, -8.1, -34.93, km, "CEMADEN_PED", id, T0.plusSeconds(600), T0, null, mm, null, null);
    }

    static String exporta(AlertaProperties props, PointRain10MinComposer.Metodo metodo) throws Exception {
        FloodPointRepository points = mock(FloodPointRepository.class);
        PointRain10MinRepository repo = mock(PointRain10MinRepository.class);
        when(points.findBySlug("AV_RECIFE_IBURA")).thenReturn(Optional.of(FloodPoint.builder().id(1L).slug("AV_RECIFE_IBURA").build()));
        when(repo.blocks(anyLong(), any(), any(), anyDouble(), anyBoolean())).thenReturn(List.of(ped("A", 0.7, 1.0), ped("B", 3.44, 3.0)));
        when(repo.monthStatus(anyList(), any(), any())).thenReturn(Map.of());
        StringWriter w = new StringWriter();
        PointRain10MinExportServiceImpl s = new PointRain10MinExportServiceImpl(points, repo, props);
        if (metodo == null) s.writeCsv("AV_RECIFE_IBURA", T0, T0.plusSeconds(600), w);
        else s.writeCsv("AV_RECIFE_IBURA", T0, T0.plusSeconds(600), w, metodo);
        return w.toString();
    }

    @Test
    void maisProximaEscreveADistanciaEOMetodo() throws Exception {
        String[] l = exporta(new AlertaProperties(), PointRain10MinComposer.Metodo.MAIS_PROXIMA).split("\n");
        assertThat(l[0]).isEqualTo("slot_end_utc,mm,station,n_valid,long_block,block_minutes,station_km,metodo");
        assertThat(l[1]).isEqualTo("2023-02-06T12:10:00Z,1.0,A,2,0,10,0.7,MAIS_PROXIMA");
    }

    @Test
    void semMetodoUsaOPadraoDaConfiguracao() throws Exception {
        assertThat(exporta(new AlertaProperties(), null).split("\n")[1]).isEqualTo("2023-02-06T12:10:00Z,3.0,B,2,0,10,3.44,MAXIMO");
        AlertaProperties p = new AlertaProperties();
        p.getRain().setMetodoChuvaPonto(PointRain10MinComposer.Metodo.IDW);
        assertThat(exporta(p, null).split("\n")[1]).endsWith(",IDW,2,0,10,0.7,IDW");
    }
}
