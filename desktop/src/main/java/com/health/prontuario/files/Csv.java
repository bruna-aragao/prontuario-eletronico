package com.health.prontuario.files;

import java.util.ArrayList;
import java.util.List;

/**
 * Formato CSV do projeto: separador ";" (padrão do Excel em português), UTF-8,
 * campos com ";" ou aspas vão entre aspas duplas e aspas internas são dobradas ("").
 * Inclui proteção contra CSV Injection (fórmulas iniciadas por =, +, -, @ ou tabulação).
 */
public final class Csv {

    public static final char SEPARADOR = ';';

    private Csv() { }

    /** Divide uma linha em campos. Lança IllegalArgumentException se as aspas estiverem erradas. */
    public static List<String> dividir(String linha) {
        List<String> campos = new ArrayList<>();
        StringBuilder atual = new StringBuilder();
        boolean entreAspas = false;
        boolean campoComAspas = false;
        int i = 0;
        while (i < linha.length()) {
            char c = linha.charAt(i);
            if (entreAspas) {
                if (c == '"') {
                    if (i + 1 < linha.length() && linha.charAt(i + 1) == '"') {
                        atual.append('"');
                        i++;
                    } else {
                        entreAspas = false;
                    }
                } else {
                    atual.append(c);
                }
            } else if (c == '"') {
                if (atual.length() > 0 || campoComAspas) {
                    throw new IllegalArgumentException("aspas fora de lugar");
                }
                entreAspas = true;
                campoComAspas = true;
            } else if (c == SEPARADOR) {
                campos.add(atual.toString());
                atual.setLength(0);
                campoComAspas = false;
            } else {
                if (campoComAspas) {
                    throw new IllegalArgumentException("texto depois das aspas de fechamento");
                }
                atual.append(c);
            }
            i++;
        }
        if (entreAspas) {
            throw new IllegalArgumentException("aspas não fechadas");
        }
        campos.add(atual.toString());
        return campos;
    }

    /** Prepara um valor para gravar: evita execução de fórmulas no Excel, limpa quebras e protege ";" e ". */
    public static String escapar(String valor) {
        if (valor == null) {
            return "";
        }
        String v = valor.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ');
        if (!v.isEmpty()) {
            char primeiro = v.charAt(0);
            if (primeiro == '=' || primeiro == '+' || primeiro == '-' || primeiro == '@' || primeiro == '\t') {
                v = "'" + v;
            }
        }
        if (v.indexOf(SEPARADOR) >= 0 || v.indexOf('"') >= 0) {
            return '"' + v.replace("\"", "\"\"") + '"';
        }
        return v;
    }

    public static String juntar(String... campos) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < campos.length; i++) {
            if (i > 0) sb.append(SEPARADOR);
            sb.append(escapar(campos[i]));
        }
        return sb.toString();
    }
}
