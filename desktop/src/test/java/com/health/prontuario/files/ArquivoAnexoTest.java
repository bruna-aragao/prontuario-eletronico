package com.health.prontuario.files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import org.junit.jupiter.api.Test;

/** Arquivo anexado ao exame: cenários normal, limite e falha. */
class ArquivoAnexoTest {

    private static File temp(String sufixo, int bytes) throws Exception {
        File f = File.createTempFile("exame", sufixo);
        f.deleteOnExit();
        try (RandomAccessFile r = new RandomAccessFile(f, "rw")) {
            r.setLength(bytes);
        }
        return f;
    }

    @Test
    void normalAceitaPdfPngEJpg() throws Exception {
        File pdf = temp(".pdf", 100);
        assertEquals(pdf, ArquivoAnexo.validar(pdf));
        ArquivoAnexo.validar(temp(".PNG", 10));
        ArquivoAnexo.validar(temp(".jpeg", 10));
        assertEquals("application/pdf", ArquivoAnexo.tipoConteudo("a.pdf"));
        assertEquals("image/jpeg", ArquivoAnexo.tipoConteudo("a.JPG"));
    }

    @Test
    void limiteDe5MbEDeUmByte() throws Exception {
        ArquivoAnexo.validar(temp(".pdf", 1));
        ArquivoAnexo.validar(temp(".pdf", (int) ArquivoAnexo.TAMANHO_MAXIMO));
        ArquivoInvalidoException grande = assertThrows(ArquivoInvalidoException.class,
                () -> ArquivoAnexo.validar(temp(".pdf", (int) ArquivoAnexo.TAMANHO_MAXIMO + 1)));
        assertTrue(grande.getMessage().contains("5 MB"));
    }

    @Test
    void falhaSemArquivoInexistentePastaVazioOuFormatoErrado() throws Exception {
        assertThrows(ArquivoInvalidoException.class, () -> ArquivoAnexo.validar(null));
        assertThrows(ArquivoInvalidoException.class, () -> ArquivoAnexo.validar(new File("nao-existe.pdf")));
        File pasta = Files.createTempDirectory("pasta").toFile();
        pasta.deleteOnExit();
        assertThrows(ArquivoInvalidoException.class, () -> ArquivoAnexo.validar(pasta));
        assertThrows(ArquivoInvalidoException.class, () -> ArquivoAnexo.validar(temp(".pdf", 0)));
        ArquivoInvalidoException formato = assertThrows(ArquivoInvalidoException.class,
                () -> ArquivoAnexo.validar(temp(".exe", 10)));
        assertTrue(formato.getMessage().contains("PDF, PNG ou JPG"));
        assertNull(ArquivoAnexo.tipoConteudo("planilha.xlsx"));
    }

    @Test
    void nomeSeguroTiraAcentosECaracteresEspeciais() {
        assertEquals("Hemograma_Joao.pdf", ArquivoAnexo.nomeSeguro("Hemograma_João.pdf"));
        assertEquals("a_b_c.pdf", ArquivoAnexo.nomeSeguro("a\"b?c.pdf"));
    }
}
