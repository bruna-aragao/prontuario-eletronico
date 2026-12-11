package com.health.prontuario.exception;

/**
 * Exceção lançada quando um usuário informa credenciais válidas,
 * porém tenta entrar pela aba errada na tela de login
 * (por exemplo, conta de funcionário tentando entrar pela aba de paciente).
 */
public class PortalAcessoException extends RuntimeException {
    public PortalAcessoException(String message) {
        super(message);
    }
}
