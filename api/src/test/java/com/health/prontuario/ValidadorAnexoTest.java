package com.health.prontuario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.health.prontuario.service.ValidadorAnexo;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** Arquivo do exame: cenários normal, limite e falha. */
class ValidadorAnexoTest {

    private static byte[] pdf(int tamanho) {
        byte[] b = new byte[tamanho];
        byte[] cab = "%PDF-1.4".getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(cab, 0, b, 0, Math.min(cab.length, tamanho));
        return b;
    }

    private static byte[] png() {
        return new byte[] {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0};
    }

    private static byte[] jpg() {
        return new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0};
    }

    @Test
    void normalAceitaPdfPngEJpgComAssinaturaCorreta() {
        assertEquals("application/pdf", ValidadorAnexo.validar("exame.pdf", pdf(100)).tipo());
        assertEquals("image/png", ValidadorAnexo.validar("Raio-X.PNG", png()).tipo());
        assertEquals("image/jpeg", ValidadorAnexo.validar("foto.jpeg", jpg()).tipo());
        assertEquals("image/jpeg", ValidadorAnexo.validar("foto.jpg", jpg()).tipo());
    }

    @Test
    void limiteAceitaExatamente5MbERecusaUmByteAMais() {
        assertEquals(ValidadorAnexo.TAMANHO_MAXIMO, ValidadorAnexo.validar("g.pdf", pdf(ValidadorAnexo.TAMANHO_MAXIMO)).conteudo().length);
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> ValidadorAnexo.validar("g.pdf", pdf(ValidadorAnexo.TAMANHO_MAXIMO + 1)));
        assertTrue(e.getMessage().contains("5 MB"));
        // limite inferior: 1 byte vazio não vale, mas o menor PDF válido (a assinatura) vale
        assertThrows(IllegalArgumentException.class, () -> ValidadorAnexo.validar("v.pdf", new byte[0]));
        assertEquals("application/pdf", ValidadorAnexo.validar("v.pdf", pdf(5)).tipo());
    }

    @Test
    void falhaComExtensaoErradaNomeVazioOuConteudoQueNaoCombina() {
        assertThrows(IllegalArgumentException.class, () -> ValidadorAnexo.validar("virus.exe", pdf(50)));
        assertThrows(IllegalArgumentException.class, () -> ValidadorAnexo.validar("sem-extensao", pdf(50)));
        assertThrows(IllegalArgumentException.class, () -> ValidadorAnexo.validar("   ", pdf(50)));
        assertThrows(IllegalArgumentException.class, () -> ValidadorAnexo.validar(null, pdf(50)));
        assertThrows(IllegalArgumentException.class, () -> ValidadorAnexo.validar("texto.pdf",
                "isto não é um pdf".getBytes(StandardCharsets.UTF_8)));
        assertThrows(IllegalArgumentException.class, () -> ValidadorAnexo.validar("foto.png", jpg()));
        assertThrows(IllegalArgumentException.class, () -> ValidadorAnexo.validar("a.pdf", null));
    }

    @Test
    void nomeComCaminhoOuCaracteresPerigososEhLimpo() {
        assertEquals("exame.pdf", ValidadorAnexo.validar("C:\\Users\\ana\\exame.pdf", pdf(20)).nome());
        assertEquals("exame.pdf", ValidadorAnexo.validar("../../etc/exame.pdf", pdf(20)).nome());
        String longo = "x".repeat(300) + ".pdf";
        String limpo = ValidadorAnexo.validar(longo, pdf(20)).nome();
        assertEquals(100, limpo.length());
        assertTrue(limpo.endsWith(".pdf"));
    }
}
