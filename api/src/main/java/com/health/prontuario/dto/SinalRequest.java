package com.health.prontuario.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;

/** Unidades: bpm, % e °C. Informe ao menos um sinal. Se medidoEm faltar, usa o horário atual. */
public record SinalRequest(
        @Min(20) @Max(250) Integer frequenciaCardiaca,
        @Min(50) @Max(100) Integer saturacaoO2,
        @DecimalMin("30.0") @DecimalMax("45.0") Double temperaturaC,
        Instant medidoEm) { }
