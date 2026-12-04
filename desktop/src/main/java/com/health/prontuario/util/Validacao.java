package com.health.prontuario.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;

/**
 * Validações dos campos da tela. Cada método lança IllegalArgumentException com uma
 * mensagem que diz qual campo está errado e como corrigir.
 */
public final class Validacao {

    private static final DateTimeFormatter DATA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    private Validacao() { }

    /** Texto obrigatório; devolve o valor sem espaços nas pontas. */
    public static String obrigatorio(String campo, String valor) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(campo + " é obrigatório.");
        }
        return valor.trim();
    }

    /** Data no formato dd/mm/aaaa, que não pode ser posterior a hoje. */
    public static LocalDate dataNascimento(String texto, LocalDate hoje) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("Data de nascimento é obrigatória.");
        }
        LocalDate data;
        try {
            data = LocalDate.parse(texto.trim(), DATA);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "Data de nascimento inválida. Use o formato dd/mm/aaaa, por exemplo 25/03/1990.");
        }
        if (data.isAfter(hoje)) {
            throw new IllegalArgumentException("Data de nascimento não pode estar no futuro.");
        }
        return data;
    }

    /** Inteiro entre min e max; devolve null se o campo estiver vazio (sinal não medido). */
    public static Integer inteiro(String campo, String texto, int min, int max, String unidade) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        String msg = campo + " deve ser um número inteiro entre " + min + " e " + max + " " + unidade + ".";
        try {
            int v = Integer.parseInt(texto.trim());
            if (v < min || v > max) {
                throw new IllegalArgumentException(msg);
            }
            return v;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(msg);
        }
    }

    /** Decimal entre min e max (aceita vírgula ou ponto); devolve null se o campo estiver vazio. */
    public static Double decimal(String campo, String texto, double min, double max, String unidade) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        String msg = campo + " deve ser um número entre " + String.format(PT_BR, "%.1f", min)
                + " e " + String.format(PT_BR, "%.1f", max) + " " + unidade + ".";
        try {
            double v = Double.parseDouble(texto.trim().replace(',', '.'));
            if (!Double.isFinite(v) || v < min || v > max) {
                throw new IllegalArgumentException(msg);
            }
            return v;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(msg);
        }
    }

    /** Login do sistema: 3 a 30 caracteres (letras, números, ponto, hífen, sublinhado); devolve em minúsculas. */
    public static String login(String texto) {
        String t = texto == null ? "" : texto.trim().toLowerCase(java.util.Locale.ROOT);
        if (!t.matches("[a-z0-9._-]{3,30}")) {
            throw new IllegalArgumentException(
                    "Login deve ter de 3 a 30 caracteres: letras, números, ponto, hífen ou sublinhado (sem espaços).");
        }
        return t;
    }

    /** Senha nova: de 6 a 72 caracteres, igual à confirmação. */
    public static String senhaNova(String senha, String confirmacao) {
        if (senha == null || senha.length() < 6 || senha.length() > 72) {
            throw new IllegalArgumentException("A senha deve ter de 6 a 72 caracteres.");
        }
        if (!senha.equals(confirmacao)) {
            throw new IllegalArgumentException("A confirmação da senha não confere. Digite a mesma senha nos dois campos.");
        }
        return senha;
    }

    /** Data (dd/mm/aaaa) e hora (hh:mm) de um agendamento. Não aceita instante já passado. */
    public static java.time.LocalDateTime dataHoraFutura(String data, String hora, java.time.LocalDateTime agora) {
        java.time.LocalDate d;
        java.time.LocalTime h;
        try {
            d = java.time.LocalDate.parse(data == null ? "" : data.trim(),
                    java.time.format.DateTimeFormatter.ofPattern("dd/MM/uuuu")
                            .withResolverStyle(java.time.format.ResolverStyle.STRICT));
        } catch (java.time.format.DateTimeParseException e) {
            throw new IllegalArgumentException("Data inválida. Use o formato dd/mm/aaaa, por exemplo 25/12/2026.");
        }
        try {
            h = java.time.LocalTime.parse(hora == null ? "" : hora.trim(),
                    java.time.format.DateTimeFormatter.ofPattern("HH:mm")
                            .withResolverStyle(java.time.format.ResolverStyle.STRICT));
        } catch (java.time.format.DateTimeParseException e) {
            throw new IllegalArgumentException("Hora inválida. Use o formato hh:mm, por exemplo 14:30.");
        }
        java.time.LocalDateTime resultado = java.time.LocalDateTime.of(d, h);
        if (resultado.isBefore(agora)) {
            throw new IllegalArgumentException("A data e a hora devem ser futuras.");
        }
        return resultado;
    }
}
