package com.health.prontuario.files;

/** Arquivo que não pode ser lido ou gravado. A mensagem já é escrita para o usuário. */
public class ArquivoInvalidoException extends Exception {

    private static final long serialVersionUID = 1L;

    public ArquivoInvalidoException(String mensagem) {
        super(mensagem);
    }
}
