package com.health.prontuario.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Cria o acesso (perfil PACIENTE) de um paciente já cadastrado. */
public record UsuarioRequest(
        @NotBlank(message = "informe o login") String login,
        @NotBlank(message = "informe a senha") @Size(min = 6, max = 72, message = "a senha deve ter de 6 a 72 caracteres") String senha,
        @NotNull(message = "informe o paciente") Long pacienteId) { }
