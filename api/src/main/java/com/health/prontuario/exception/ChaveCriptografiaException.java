package com.health.prontuario.exception;

/**
 * Exceção lançada quando não é possível decifrar uma nota clínica ou anexo de exame
 * porque a CRYPTO_KEY atual não corresponde à chave usada na gravação (ou o dado foi adulterado).
 */
public class ChaveCriptografiaException extends IllegalStateException {

    public ChaveCriptografiaException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
