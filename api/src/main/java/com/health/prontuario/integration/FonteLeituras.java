package com.health.prontuario.integration;

import com.health.prontuario.dto.SinalRequest;

/**
 * Fonte externa de leituras de sinais vitais.
 * Unidades das leituras: frequência cardíaca em bpm, saturação de O2 em %, temperatura em °C.
 */
public interface FonteLeituras {

    /** Nome gravado como responsável pela leitura (campo registradoPor). */
    String nome();

    /** Próxima leitura disponível. Cada chamada avança a fonte. */
    SinalRequest proximaLeitura();
}
