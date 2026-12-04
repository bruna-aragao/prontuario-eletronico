package com.health.prontuario.files;

import java.io.File;
import java.util.Locale;

/**
 * Confere o arquivo escolhido como anexo de exame antes de enviar: precisa existir, ser legível,
 * ter extensão PDF, PNG ou JPG e tamanho entre 1 byte e 5 MB (a API repete essas regras).
 */
public final class ArquivoAnexo {

    public static final long TAMANHO_MAXIMO = 5L * 1024 * 1024;

    private ArquivoAnexo() { }

    public static File validar(File f) throws ArquivoInvalidoException {
        if (f == null) {
            throw new ArquivoInvalidoException("Escolha o arquivo do exame.");
        }
        if (!f.exists()) {
            throw new ArquivoInvalidoException("O arquivo \"" + f.getName() + "\" não foi encontrado.");
        }
        if (!f.isFile()) {
            throw new ArquivoInvalidoException("\"" + f.getName() + "\" não é um arquivo.");
        }
        if (!f.canRead()) {
            throw new ArquivoInvalidoException("Sem permissão para ler \"" + f.getName() + "\".");
        }
        if (tipoConteudo(f.getName()) == null) {
            throw new ArquivoInvalidoException("Formato não aceito. Escolha um arquivo PDF, PNG ou JPG.");
        }
        if (f.length() == 0) {
            throw new ArquivoInvalidoException("O arquivo \"" + f.getName() + "\" está vazio.");
        }
        if (f.length() > TAMANHO_MAXIMO) {
            throw new ArquivoInvalidoException("O arquivo passa de 5 MB. Escolha um arquivo menor.");
        }
        return f;
    }

    /** Tipo MIME pela extensão, ou null se não for PDF, PNG ou JPG. */
    public static String tipoConteudo(String nome) {
        String n = nome == null ? "" : nome.toLowerCase(Locale.ROOT);
        if (n.endsWith(".pdf")) return "application/pdf";
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) return "image/jpeg";
        return null;
    }

    /** Nome seguro para o envio: sem acentos, caminhos ou caracteres especiais. */
    public static String nomeSeguro(String nome) {
        String sem = java.text.Normalizer.normalize(nome == null ? "" : nome, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sem.replaceAll("[^A-Za-z0-9._ -]", "_");
    }
}
