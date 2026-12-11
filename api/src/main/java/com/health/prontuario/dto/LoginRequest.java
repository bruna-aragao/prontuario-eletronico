package com.health.prontuario.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Objeto de transferência com os dados enviados na tela de login.
 * O campo tipoAcesso identifica qual botão o usuário selecionou ("PACIENTE" ou "FUNCIONARIO").
 */
public record LoginRequest(
        @NotBlank(message = "informe o login") String login,
        @NotBlank(message = "informe a senha") String senha,
        String tipoAcesso) {

    /** Construtor auxiliar utilizado por testes ou integrações que não informam tipoAcesso. */
    public LoginRequest(String login, String senha) {
        this(login, senha, null);
    }
}
