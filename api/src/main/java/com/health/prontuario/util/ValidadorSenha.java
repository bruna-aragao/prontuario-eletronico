package com.health.prontuario.util;

import java.util.regex.Pattern;

public class ValidadorSenha {

    private static final int MINIMO_CARACTERES = 12;
    private static final Pattern MAIUSCULA = Pattern.compile("[A-Z]");
    private static final Pattern MINUSCULA = Pattern.compile("[a-z]");
    private static final Pattern NUMERO = Pattern.compile("[0-9]");
    private static final Pattern SIMBOLO = Pattern.compile("[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>?]");

    public static void validar(String senha) {
        if (senha == null || senha.isBlank()) {
            throw new IllegalArgumentException("Senha não pode estar vazia");
        }

        if (senha.length() < MINIMO_CARACTERES) {
            throw new IllegalArgumentException(
                    "Senha deve ter pelo menos " + MINIMO_CARACTERES + " caracteres");
        }

        if (!MAIUSCULA.matcher(senha).find()) {
            throw new IllegalArgumentException(
                    "Senha deve conter pelo menos uma letra maiúscula");
        }

        if (!MINUSCULA.matcher(senha).find()) {
            throw new IllegalArgumentException(
                    "Senha deve conter pelo menos uma letra minúscula");
        }

        if (!NUMERO.matcher(senha).find()) {
            throw new IllegalArgumentException(
                    "Senha deve conter pelo menos um número");
        }

        if (!SIMBOLO.matcher(senha).find()) {
            throw new IllegalArgumentException(
                    "Senha deve conter pelo menos um símbolo especial (!@#$%^&*...)");
        }
    }

    public static boolean ehValida(String senha) {
        try {
            validar(senha);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
