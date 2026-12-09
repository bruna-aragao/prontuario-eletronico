package com.health.prontuario.service;

import com.health.prontuario.model.Usuario;

/** Regras de segurança para criação, alteração e redefinição de senhas. */
public final class ValidadorSenha {

    private ValidadorSenha() { }

    public static void validarForte(String login, String senha) {
        if (senha == null || senha.length() < 8 || senha.length() > 72) {
            throw new IllegalArgumentException("A senha deve ter entre 8 e 72 caracteres.");
        }
        String normLogin = Usuario.normalizar(login);
        if (!normLogin.isEmpty() && senha.toLowerCase(java.util.Locale.ROOT).contains(normLogin)) {
            throw new IllegalArgumentException("A senha não pode conter o seu login de acesso.");
        }
        boolean maiuscula = false;
        boolean minuscula = false;
        boolean digito = false;
        boolean especial = false;
        for (int i = 0; i < senha.length(); i++) {
            char c = senha.charAt(i);
            if (Character.isUpperCase(c)) maiuscula = true;
            else if (Character.isLowerCase(c)) minuscula = true;
            else if (Character.isDigit(c)) digito = true;
            else if (!Character.isWhitespace(c)) especial = true;
        }
        if (!maiuscula || !minuscula || !digito || !especial) {
            throw new IllegalArgumentException(
                    "A senha deve conter ao menos 1 letra maiúscula, 1 minúscula, 1 número e 1 caractere especial (ex.: @, #, !).");
        }
    }
}
