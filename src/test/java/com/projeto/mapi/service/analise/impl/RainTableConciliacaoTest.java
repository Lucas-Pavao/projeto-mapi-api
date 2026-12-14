package com.projeto.mapi.service.analise.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.projeto.mapi.config.IngestionProperties;
import com.projeto.mapi.model.FloodPoint;
import com.projeto.mapi.repository.FloodPointRepository;
import com.projeto.mapi.repository.analise.PointRain10MinRepository;
import com.projeto.mapi.repository.analise.PointRain10MinRepository.Block;
import com.projeto.mapi.repository.analise.PointRainRepository;
import com.projeto.mapi.service.analise.RainEventParams;
import com.projeto.mapi.service.analise.RainEventService;
import com.projeto.mapi.service.analise.RainTableCalculator;
import com.projeto.mapi.service.analise.RainTableParams;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.ChronoField;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.zip.GZIPInputStream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Conciliação da onda 21 (fase 2): roda o {@link RainTableServiceImpl} de verdade sobre a série de Ibura extraída do
 * banco por {@code scripts/onda21/extrair.sh} (só leitura). Só os repositórios são trocados por leitores dos CSVs; o
 * resto (composição de 10 min, detector, cálculo) é o código da rota. Fica desligado sem
 * {@code -Dconciliacao.dir=<pasta da extração>}; grava {@code tabela_ibura_gap<g>.json} na mesma pasta.
 *
 * <p>Uso: {@code ./mvnw test -Dtest=RainTableConciliacaoTest -Dconciliacao.dir=/caminho/exports/onda21}
 */
class RainTableConciliacaoTest {

    private static final DateTimeFormatter PG = new DateTimeFormatterBuilder().appendPattern("yyyy-MM-dd HH:mm:ss")
            .optionalStart().appendFraction(ChronoField.NANO_OF_SECOND, 0, 9, true).optionalEnd()
            .appendPattern("X").toFormatter();

    static Instant ts(String s) {
        if (s == null || s.isEmpty()) return null;
        return OffsetDateTime.parse(s, PG).toInstant();
    }

    static List<String[]> csv(Path p) throws Exception {
        List<String[]> out = new ArrayList<>();
        try (var r = new BufferedReader(new InputStreamReader(new GZIPInputStream(Files.newInputStream(p)), StandardCharsets.UTF_8))) {
            r.readLine();
            for (String ln; (ln = r.readLine()) != null; ) out.add(ln.split(",", -1));
        }
        return out;
    }

    @Test
    void ibura() throws Exception {
        String dir = System.getProperty("conciliacao.dir");
        Assumptions.assumeTrue(dir != null && !dir.isBlank(), "sem -Dconciliacao.dir: conciliação desligada");
        Path d = Path.of(dir);
        if (System.getenv("MAPI_DB_PASS") != null && Boolean.getBoolean("conciliacao.banco")) {
            run(d, bancoSoLeitura());
            return;
        }

        List<PointRainRepository.StoredHour> hours = new ArrayList<>();
        for (String[] c : csv(d.resolve("ibura_mp_hourly.csv.gz"))) {
            hours.add(new PointRainRepository.StoredHour(ts(c[0]), c[1].isEmpty() ? null : Double.parseDouble(c[1]),
                    c[2].isEmpty() ? null : c[2], c[3].isEmpty() ? null : Double.parseDouble(c[3]), 1, 1, null, null));
        }
        // canonical_id, lat, lon, km, source, station_id, ts_utc, interval_start_utc, value, prev_ts
        List<Block> blocks = new ArrayList<>();
        for (String[] c : csv(d.resolve("ibura_blocks.csv.gz"))) {
            blocks.add(new Block(c[0], Double.parseDouble(c[1]), Double.parseDouble(c[2]), Double.parseDouble(c[3]), c[4], c[5],
                    ts(c[6]), ts(c[7]), ts(c[9]), Double.parseDouble(c[8]), null, null));
        }
        Map<String, String> month = new HashMap<>();
        for (String[] c : csv(d.resolve("ibura_month_status.csv.gz"))) month.put(PointRain10MinRepository.key(c[0], ts(c[1])), c[2]);

        FloodPoint pt = FloodPoint.builder().slug("AV_RECIFE_IBURA").name("Ibura").latitude(-8.10791).longitude(-34.927138).build();
        pt.setId(1L);
        FloodPointRepository fp = mock(FloodPointRepository.class);
        when(fp.findBySlug("AV_RECIFE_IBURA")).thenReturn(Optional.of(pt));
        PointRainRepository pr = mock(PointRainRepository.class);
        when(pr.pointHours(anyLong(), anyString(), any(), any())).thenAnswer(a -> {
            Instant f = a.getArgument(2), t = a.getArgument(3);
            return hours.stream().filter(h -> !h.hourEndUtc().isBefore(f) && !h.hourEndUtc().isAfter(t)).toList();
        });
        PointRain10MinRepository tm = mock(PointRain10MinRepository.class);
        when(tm.blocks(anyLong(), any(), any(), anyDouble(), anyBoolean())).thenAnswer(a -> {
            Instant f = a.getArgument(1), t = a.getArgument(2);
            return blocks.stream().filter(b -> b.ts().isAfter(f) && !b.ts().isAfter(t)).toList();
        });
        when(tm.monthStatus(anyList(), any(), any())).thenReturn(month);
        run(d, new Repos(fp, pr, tm));
    }

    record Repos(FloodPointRepository fp, PointRainRepository pr, PointRain10MinRepository tm) {}

    /**
     * Os repositórios de verdade sobre o banco local, numa conexão só de leitura ({@code default_transaction_read_only}),
     * sem subir o Spring (os coletores escreveriam no banco). Uso:
     * {@code MAPI_DB_PASS=... ./mvnw test -Dtest=RainTableConciliacaoTest -Dconciliacao.dir=<pasta> -Dconciliacao.banco=true}.
     */
    static Repos bancoSoLeitura() {
        var ds = new org.springframework.jdbc.datasource.DriverManagerDataSource(System.getProperty("conciliacao.url",
                "jdbc:postgresql://127.0.0.1:5433/mapi_db?options=-c%20default_transaction_read_only=on"),
                "mapi_user", System.getenv("MAPI_DB_PASS"));
        var jdbc = new org.springframework.jdbc.core.JdbcTemplate(ds);
        Map<String, Object> row = jdbc.queryForMap("SELECT id, name, latitude, longitude FROM flood_points WHERE slug = 'AV_RECIFE_IBURA'");
        FloodPoint pt = FloodPoint.builder().slug("AV_RECIFE_IBURA").name((String) row.get("name"))
                .latitude(((Number) row.get("latitude")).doubleValue()).longitude(((Number) row.get("longitude")).doubleValue()).build();
        pt.setId(((Number) row.get("id")).longValue());
        FloodPointRepository fp = mock(FloodPointRepository.class);
        when(fp.findBySlug("AV_RECIFE_IBURA")).thenReturn(Optional.of(pt));
        return new Repos(fp, new PointRainRepository(jdbc, new ObjectMapper()), new PointRain10MinRepository(jdbc));
    }

    static void run(Path d, Repos r0) throws Exception {
        IngestionProperties ip = new IngestionProperties();
        ip.setCodeVersion("conciliacao-onda21");
        var service = new RainTableServiceImpl(r0.fp(), r0.pr(), r0.tm(), mock(RainEventService.class), ip);

        ObjectMapper om = new ObjectMapper().registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS).enable(SerializationFeature.INDENT_OUTPUT);
        Instant from = Instant.parse(System.getProperty("conciliacao.from", "2021-09-01T00:00:00Z"));
        Instant to = Instant.parse(System.getProperty("conciliacao.to", "2026-11-16T17:00:00Z"));
        double[] cuts = java.util.Arrays.stream(System.getProperty("conciliacao.cuts", "0.2,5.03,25.15").split(","))
                .mapToDouble(Double::parseDouble).toArray();
        String sufixo = System.getProperty("conciliacao.sufixo", "");
        for (int gap : new int[]{3, 6, 12}) {
            var out = new HashMap<String, Object>();
            for (var s : List.of(RainTableParams.Section.COBERTURA, RainTableParams.Section.CLASSES,
                    RainTableParams.Section.TRANSICOES, RainTableParams.Section.ACUMULADO, RainTableParams.Section.PROXIMAS4H,
                    RainTableParams.Section.DIAS, RainTableParams.Section.SAZONALIDADE)) {
                var p = new RainTableParams("AV_RECIFE_IBURA", from, to, RainEventParams.RainSource.CEMADEN_PED_MP, gap, 0.2,
                        cuts, RainTableParams.DEFAULT_XS, RainTableParams.DEFAULT_Y, s, "json");
                var r = service.table(p);
                out.put(s.label(), switch (s) {
                    case COBERTURA -> r.table().cobertura();
                    case CLASSES -> r.table().classes();
                    case TRANSICOES -> r.table().transicoes();
                    case ACUMULADO -> r.table().acumulado();
                    case PROXIMAS4H -> r.table().proximas4h();
                    case DIAS -> r.table().dias();
                    default -> r.table().sazonalidade();
                });
                out.put(s.label() + "_datasetId", r.table().manifest().datasetId());
            }
            // colunas novas dos eventos, pelo mesmo caminho da rota (série com margem e eventExtra)
            var pe = new RainTableParams("AV_RECIFE_IBURA", from, to, RainEventParams.RainSource.CEMADEN_PED_MP, gap, 0.2,
                    cuts, RainTableParams.DEFAULT_XS, RainTableParams.DEFAULT_Y, RainTableParams.Section.EVENTOS, "json");
            var ps = service.series(pe, r0.fp().findBySlug("AV_RECIFE_IBURA").orElseThrow(), true);
            List<Map<String, Object>> evs = new ArrayList<>();
            for (var e : ps.events()) {
                if (!e.endUtc().isAfter(from) || !e.startUtc().isBefore(to)) continue;
                var x = RainTableCalculator.eventExtra(ps.hours(), ps.steps(), e, cuts);
                Map<String, Object> m = new java.util.LinkedHashMap<>();
                m.put("inicio", e.startUtc().plusSeconds(3600).toString());
                m.put("fim", e.endUtc().toString());
                m.put("total_mm", e.totalMm());
                m.put("max60", x.max60minMovelMm());
                m.put("max10", x.max10minMm());
                m.put("classe_inicio", x.classeInicio());
                m.put("horas_ate_pico", x.horasAtePico());
                m.put("mm_antes_pico", x.mmAntesDoPico());
                evs.add(m);
            }
            out.put("eventos", evs);
            Files.writeString(d.resolve("tabela_ibura_gap" + gap + sufixo + ".json"), om.writeValueAsString(out));
        }
    }
}
