package com.health.prontuario.dto;

import jakarta.validation.constraints.Size;

/** Atualização de dados clínicos de alerta (alergias, tipo sanguíneo e comorbidades) pelo médico. */
public record DadosClinicosRequest(
        @Size(max = 10) String tipoSanguineo,
        @Size(max = 500) String alergias,
        @Size(max = 500) String comorbidades) { }
