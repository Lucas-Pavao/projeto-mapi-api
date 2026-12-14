package com.projeto.mapi.service.analise;

import com.projeto.mapi.dto.RainTableDTO;

/** Tabela de 5 anos da chuva do ponto (onda 21). Só leitura. */
public interface RainTableService {

    /** {@code csv} só existe quando uma seção foi pedida (não {@code TUDO}). */
    record TableResult(RainTableDTO table, String csv) {}

    TableResult table(RainTableParams params);
}
