package com.health.prontuario.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record TriagemRequest(
        @NotNull Long pacienteId,
        @NotBlank String sintomas,
        String historicoMedicacoes,
        String alergias,
        String medicamentosEmUso,
        @NotNull String prioridade) {

    public TriagemRequest(Long pacienteId, String sintomas, String prioridade) {
        this(pacienteId, sintomas, null, null, null, prioridade);
    }
}
