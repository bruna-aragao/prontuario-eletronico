package com.health.prontuario.service;

import java.util.Locale;

/**
 * Regras do arquivo anexado a um exame: PDF, PNG ou JPG, de 1 byte a 5 MB, e o conteúdo
 * precisa começar com a assinatura do formato (não basta trocar a extensão).
 */
public final class ValidadorAnexo {

    public static final int TAMANHO_MAXIMO = 5 * 1024 * 1024;

    /** Resultado da validação. */
    public record Anexo(String nome, String tipo, byte[] conteudo) { }

    private ValidadorAnexo() { }

    public static Anexo validar(String nomeOriginal, byte[] conteudo) {
        if (conteudo == null || conteudo.length == 0) {
            throw new IllegalArgumentException("O arquivo do exame está vazio. Anexe o PDF ou a imagem do exame.");
        }
        if (conteudo.length > TAMANHO_MAXIMO) {
            throw new IllegalArgumentException("O arquivo do exame passa de 5 MB. Anexe um arquivo menor.");
        }
        String nome = limparNome(nomeOriginal);
        String tipo;
        String minusculo = nome.toLowerCase(Locale.ROOT);
        if (minusculo.endsWith(".pdf")) {
            tipo = comeca(conteudo, '%', 'P', 'D', 'F', '-') ? "application/pdf" : null;
        } else if (minusculo.endsWith(".png")) {
            tipo = comeca(conteudo, 0x89, 'P', 'N', 'G') ? "image/png" : null;
        } else if (minusculo.endsWith(".jpg") || minusculo.endsWith(".jpeg")) {
            tipo = comeca(conteudo, 0xFF, 0xD8, 0xFF) ? "image/jpeg" : null;
        } else {
            throw new IllegalArgumentException("Formato não aceito. Anexe um arquivo PDF, PNG ou JPG.");
        }
        if (tipo == null) {
            throw new IllegalArgumentException("O conteúdo do arquivo não corresponde à extensão. Anexe o arquivo original do exame.");
        }
        return new Anexo(nome, tipo, conteudo);
    }

    /** Tira caminhos e caracteres de controle e limita o tamanho do nome. */
    static String limparNome(String original) {
        String n = original == null ? "" : original.trim();
        n = n.substring(Math.max(n.lastIndexOf('/'), n.lastIndexOf('\\')) + 1);
        n = n.replaceAll("[\\p{Cntrl}\"<>|:*?]", "_");
        if (n.isBlank()) {
            throw new IllegalArgumentException("Informe o arquivo do exame.");
        }
        if (n.length() > 100) {
            String ext = n.contains(".") ? n.substring(n.lastIndexOf('.')) : "";
            n = n.substring(0, 100 - ext.length()) + ext;
        }
        return n;
    }

    private static boolean comeca(byte[] dados, int... assinatura) {
        if (dados.length < assinatura.length) {
            return false;
        }
        for (int i = 0; i < assinatura.length; i++) {
            if ((dados[i] & 0xFF) != assinatura[i]) {
                return false;
            }
        }
        return true;
    }
}
