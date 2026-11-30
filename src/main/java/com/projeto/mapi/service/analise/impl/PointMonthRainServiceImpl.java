package com.projeto.mapi.service.analise.impl;

import com.projeto.mapi.dto.PointMonthRainDTO;
import com.projeto.mapi.repository.analise.PointRainRepository;
import com.projeto.mapi.service.analise.PointMonthRainService;
import com.projeto.mapi.service.analise.PointRainService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PointMonthRainServiceImpl implements PointMonthRainService {

    static final ZoneId LOCAL = ZoneId.of("America/Recife");

    private final PointRainRepository repo;
    private final Clock clock;

    @Override
    public Optional<PointMonthRainDTO> monthToDate(String slug) {
        Instant fim = clock.instant().truncatedTo(ChronoUnit.HOURS);
        var hoje = fim.minusSeconds(1).atZone(LOCAL);
        Instant inicio = hoje.toLocalDate().withDayOfMonth(1).atStartOfDay(LOCAL).toInstant();
        int horasEsperadas = (int) Duration.between(inicio, fim).toHours();
        int diasEsperados = hoje.getDayOfMonth();
        return repo.monthSummary(slug, PointRainService.RULE_VERSION_MP, inicio, fim).map(s -> {
            int diasSemValor = diasEsperados - s.daysWithValue();
            Double total = diasSemValor > 0 || s.hoursWithValue() == 0 ? null : Math.round(s.sumMm() * 10.0) / 10.0;
            int mes = hoje.getMonthValue();
            var normal = repo.monthlyNormal(slug, mes);
            return new PointMonthRainDTO(slug, "%d-%02d".formatted(hoje.getYear(), mes), inicio, fim, total, s.hoursWithValue(),
                    horasEsperadas, diasSemValor, normal.map(n -> n.normalMm()).orElse(null),
                    normal.map(n -> n.regionName()).orElse(null), normal.isPresent() ? PointMonthRainDTO.NORMAL_SOURCE : null,
                    PointMonthRainDTO.RULE, "DADOS DA REDE OBSERVACIONAL DO CEMADEN/MCTIC; normal: APAC");
        });
    }
}
