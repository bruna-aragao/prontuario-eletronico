package com.health.prontuario.dto;

import jakarta.validation.constraints.NotBlank;

public record RedefinirSenhaRequest(
        @NotBlank(message = "informe o login") String login,
        @NotBlank(message = "informe o código de verificação") String codigo,
        @NotBlank(message = "informe a nova senha") String novaSenha) { }
