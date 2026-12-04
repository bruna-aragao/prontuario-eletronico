package com.health.prontuario;

import static org.junit.jupiter.api.Assertions.*;

import com.health.prontuario.exception.ChaveCriptografiaException;
import com.health.prontuario.exception.ErroResponse;
import com.health.prontuario.exception.GlobalExceptionHandler;
import com.health.prontuario.service.CryptoService;
import java.security.SecureRandom;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

class CryptoServiceTest {

    private static String novaChave() {
        byte[] k = new byte[32];
        new SecureRandom().nextBytes(k);
        return Base64.getEncoder().encodeToString(k);
    }

    @Test
    void cifraEDecifraDevolveOTextoOriginal() {
        CryptoService c = new CryptoService(novaChave());
        String cifrado = c.cifrar("Nota clínica ficticia");
        assertNotEquals("Nota clínica ficticia", cifrado);
        assertFalse(cifrado.contains("clínica"));
        assertEquals("Nota clínica ficticia", c.decifrar(cifrado));
    }

    @Test
    void mesmoTextoGeraCifradosDiferentesPorCausaDoIv() {
        CryptoService c = new CryptoService(novaChave());
        assertNotEquals(c.cifrar("abc"), c.cifrar("abc"));
    }

    @Test
    void chaveDiferenteOuDadoAdulteradoFalham() {
        String cifrado = new CryptoService(novaChave()).cifrar("segredo");
        assertThrows(IllegalStateException.class, () -> new CryptoService(novaChave()).decifrar(cifrado));

        CryptoService c = new CryptoService(novaChave());
        byte[] bytes = Base64.getDecoder().decode(c.cifrar("segredo"));
        bytes[bytes.length - 1] ^= 1;
        String adulterado = Base64.getEncoder().encodeToString(bytes);
        assertThrows(IllegalStateException.class, () -> c.decifrar(adulterado));
    }

    @Test
    void chaveComTamanhoErradoEhRejeitada() {
        assertThrows(IllegalStateException.class,
                () -> new CryptoService(Base64.getEncoder().encodeToString(new byte[16])));
    }

    @Test
    void erroDeChaveGeraExcecaoEspecificaEMensagemClaraNaApi() {
        String cifrado = new CryptoService(novaChave()).cifrar("segredo");
        ChaveCriptografiaException ex = assertThrows(ChaveCriptografiaException.class,
                () -> new CryptoService(novaChave()).decifrar(cifrado));
        assertTrue(ex.getMessage().contains("CRYPTO_KEY"));
        assertTrue(ex.getMessage().contains("chave incorreta"));

        ResponseEntity<ErroResponse> resp = new GlobalExceptionHandler().erroCriptografia(ex);
        assertEquals(500, resp.getStatusCode().value());
        assertNotNull(resp.getBody());
        assertTrue(resp.getBody().mensagem().contains("CRYPTO_KEY"));
    }
}
