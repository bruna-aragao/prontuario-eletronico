package com.health.prontuario.dto;

import com.health.prontuario.model.PrioridadeManchester;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TriagemRequest(
        @NotNull(message = "informe o paciente") Long pacienteId,
        @NotNull(message = "informe a prioridade de Manchester") PrioridadeManchester prioridade,
        @NotBlank(message = "informe os sintomas principais") @Size(max = 600) String sintomas,
        @Size(max = 400) String observacoes,
        String medicoDestino,
        @Size(max = 60) String salaConsultorio,
        @Size(max = 20) String pressaoReferencia,
        Double temperaturaReferencia,
        Integer saturacaoReferencia,
        Integer dorEscala) { }
