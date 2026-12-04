package com.health.prontuario.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SenhaRequest(
        @NotBlank(message = "informe a senha atual") String senhaAtual,
        @NotBlank(message = "informe a nova senha") @Size(min = 6, max = 72, message = "a nova senha deve ter de 6 a 72 caracteres") String novaSenha) { }
