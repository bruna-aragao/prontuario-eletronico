package com.health.prontuario.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Payload público de autocadastro exclusivo para o perfil PACIENTE. */
public record AutocadastroPacienteRequest(
        @NotBlank @Size(max = 120) String nome,
        @NotNull @Past LocalDate dataNascimento,
        @Size(max = 120) String email,
        @Size(max = 30) String telefone,
        @NotBlank @Size(min = 3, max = 30) String login,
        @NotBlank @Size(min = 6, max = 72) String senha) { }
