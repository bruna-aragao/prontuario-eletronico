package com.health.prontuario.client;

/** Falha ao falar com a API. A mensagem já é escrita para ser mostrada ao usuário. */
public class ApiException extends Exception {

    private final int status;

    /** @param status código HTTP, ou 0 quando nem chegou a haver resposta (rede, timeout...). */
    public ApiException(int status, String mensagem) {
        super(mensagem);
        this.status = status;
    }

    public int getStatus() { return status; }
}
