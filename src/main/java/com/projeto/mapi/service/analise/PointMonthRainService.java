package com.projeto.mapi.service.analise;

import com.projeto.mapi.dto.PointMonthRainDTO;

import java.util.Optional;

public interface PointMonthRainService {
    /** Vazio se o ponto não existe. */
    Optional<PointMonthRainDTO> monthToDate(String slug);
}
