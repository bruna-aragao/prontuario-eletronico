package com.health.prontuario.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;

/** Unidades: bpm, %, °C, mmHg, kg e cm. Informe ao menos um sinal. Se medidoEm faltar, usa o horário atual. */
public record SinalRequest(
        @Min(20) @Max(250) Integer frequenciaCardiaca,
        @Min(50) @Max(100) Integer saturacaoO2,
        @DecimalMin("30.0") @DecimalMax("45.0") Double temperaturaC,
        Instant medidoEm,
        @Min(50) @Max(260) Integer pressaoSistolica,
        @Min(30) @Max(160) Integer pressaoDiastolica,
        @DecimalMin("1.0") @DecimalMax("400.0") Double pesoKg,
        @DecimalMin("30.0") @DecimalMax("250.0") Double alturaCm) {

    public SinalRequest(Integer frequenciaCardiaca, Integer saturacaoO2, Double temperaturaC, Instant medidoEm) {
        this(frequenciaCardiaca, saturacaoO2, temperaturaC, medidoEm, null, null, null, null);
    }
}
