package com.health.prontuario.client;

import java.time.Instant;

/** Registro histórico de sinais vitais e antropometria. */
public record SinalDto(
        long id,
        long pacienteId,
        Integer frequenciaCardiaca,
        Integer saturacaoO2,
        Double temperaturaC,
        Integer pressaoSistolica,
        Integer pressaoDiastolica,
        Double pesoKg,
        Double alturaCm,
        Double imc,
        Instant medidoEm,
        String registradoPor) { }
