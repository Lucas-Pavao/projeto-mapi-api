package com.projeto.mapi.service.alerta;

import com.projeto.mapi.dto.LiveAccumulationDTO;

/** Acumulado do evento de chuva ao vivo, por ponto, em modo sombra (onda 21, fase 3). Só leitura; não mexe no alerta. */
public interface LiveAccumulationService {

    LiveAccumulationDTO current(int dryGapHours);
}
