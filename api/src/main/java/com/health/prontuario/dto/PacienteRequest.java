package com.health.prontuario.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import java.time.LocalDate;

public record PacienteRequest(
        @NotBlank String nome,
        @NotNull @Past LocalDate dataNascimento,
        String usuario,
        String email,
        String telefone,
        String tipoSanguineo,
        String alergias,
        String comorbidades,
        String contatoEmergencia,
        String endereco) {

    public PacienteRequest(String nome, LocalDate dataNascimento, String usuario) {
        this(nome, dataNascimento, usuario, null, null, null, null, null, null, null);
    }
}
