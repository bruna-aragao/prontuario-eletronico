package com.health.prontuario.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "informe o login") String login,
        @NotBlank(message = "informe a senha") String senha) { }
