package com.health.prontuario.service;

import com.health.prontuario.exception.ChaveCriptografiaException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Cifra/decifra notas clínicas e anexos de exames com AES-256/GCM. Formato: Base64( IV[12] + cifrado+tag ). */
@Service
public class CryptoService {

    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final SecretKey chave;
    private final SecureRandom random = new SecureRandom();

    public CryptoService(@Value("${app.crypto.key}") String chaveBase64) {
        if (chaveBase64 == null || chaveBase64.isBlank()) {
            throw new IllegalStateException("CRYPTO_KEY não definida. Gere a chave UMA vez e salve no arquivo .env "
                    + "da raiz (veja o README). Trocar a chave impede de ler notas e exames já gravados.");
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(chaveBase64.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("app.crypto.key (CRYPTO_KEY) deve estar em Base64; "
                    + "confira o valor no .env", e);
        }
        if (bytes.length != 32) {
            throw new IllegalStateException("app.crypto.key deve ter 32 bytes (AES-256)");
        }
        this.chave = new SecretKeySpec(bytes, "AES");
    }

    public String cifrar(String texto) {
        try {
            byte[] iv = new byte[IV_BYTES];
            random.nextBytes(iv);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, chave, new GCMParameterSpec(TAG_BITS, iv));
            byte[] cifrado = c.doFinal(texto.getBytes(StandardCharsets.UTF_8));
            ByteBuffer buf = ByteBuffer.allocate(iv.length + cifrado.length);
            buf.put(iv).put(cifrado);
            return Base64.getEncoder().encodeToString(buf.array());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao cifrar", e);
        }
    }

    /** Cifra bytes (anexos de exames). Formato: IV[12] + cifrado+tag. */
    public byte[] cifrarBytes(byte[] dados) {
        try {
            byte[] iv = new byte[IV_BYTES];
            random.nextBytes(iv);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, chave, new GCMParameterSpec(TAG_BITS, iv));
            byte[] cifrado = c.doFinal(dados);
            return ByteBuffer.allocate(iv.length + cifrado.length).put(iv).put(cifrado).array();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao cifrar", e);
        }
    }

    public byte[] decifrarBytes(byte[] tudo) {
        try {
            ByteBuffer buf = ByteBuffer.wrap(tudo);
            byte[] iv = new byte[IV_BYTES];
            buf.get(iv);
            byte[] cifrado = new byte[buf.remaining()];
            buf.get(cifrado);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, chave, new GCMParameterSpec(TAG_BITS, iv));
            return c.doFinal(cifrado);
        } catch (GeneralSecurityException | RuntimeException e) {
            throw new ChaveCriptografiaException(
                    "Falha ao decifrar (dado corrompido ou chave incorreta). Confira se a CRYPTO_KEY atual corresponde à chave usada na gravação.", e);
        }
    }

    public String decifrar(String base64) {
        try {
            byte[] tudo = Base64.getDecoder().decode(base64);
            ByteBuffer buf = ByteBuffer.wrap(tudo);
            byte[] iv = new byte[IV_BYTES];
            buf.get(iv);
            byte[] cifrado = new byte[buf.remaining()];
            buf.get(cifrado);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, chave, new GCMParameterSpec(TAG_BITS, iv));
            return new String(c.doFinal(cifrado), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | RuntimeException e) {
            throw new ChaveCriptografiaException(
                    "Falha ao decifrar (dado corrompido ou chave incorreta). Confira se a CRYPTO_KEY atual corresponde à chave usada na gravação.", e);
        }
    }
}
