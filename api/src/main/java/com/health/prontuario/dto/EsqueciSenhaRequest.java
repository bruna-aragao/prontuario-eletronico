package com.health.prontuario.dto;

import jakarta.validation.constraints.NotBlank;

public record EsqueciSenhaRequest(
        @NotBlank(message = "informe o login") String login,
        @NotBlank(message = "informe o e-mail ou CPF cadastrado") String emailOuCpf) { }
