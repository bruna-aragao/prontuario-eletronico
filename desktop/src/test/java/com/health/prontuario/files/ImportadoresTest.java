package com.health.prontuario.files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ImportadoresTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 3);

    private static File arquivo(String nome, String conteudo) throws IOException {
        File pasta = Files.createTempDirectory("importacao").toFile();
        pasta.deleteOnExit();
        File f = new File(pasta, nome);
        Files.writeString(f.toPath(), conteudo, StandardCharsets.UTF_8);
        f.deleteOnExit();
        return f;
    }

    // ------------------------------------------------------------ pacientes

    @Test
    void pacientesValidosSaoLidosComDatasNosDoisFormatos() throws Exception {
        File f = arquivo("p.csv", ImportadorPacientes.CABECALHO + "\n"
                + "Ana Souza;25/03/1990;ana\n"
                + "Bruno Lima;1985-01-02;\n");
        ResultadoLeitura<PacienteCsv> r = ImportadorPacientes.ler(f, HOJE);
        assertEquals(2, r.validas().size());
        assertEquals(0, r.rejeitadas().size());
        assertEquals(new PacienteCsv("Ana Souza", LocalDate.of(1990, 3, 25), "ana"), r.validas().get(0).valor());
        assertNull(r.validas().get(1).valor().usuario());
        assertEquals(LocalDate.of(1985, 1, 2), r.validas().get(1).valor().nascimento());
    }

    @Test
    void pacientesInvalidosViramRejeitadasComNumeroDaLinhaEMotivo() throws Exception {
        File f = arquivo("p.csv", ImportadorPacientes.CABECALHO + "\n"
                + "Ana Souza;25/03/1990;\n"          // linha 2: ok
                + "\n"                                // linha 3: em branco, ignorada
                + ";01/01/2000;\n"                    // linha 4: sem nome
                + "Caio;31/02/2000;\n"                // linha 5: data impossível
                + "Dora;04/12/2026;\n"                // linha 6: data futura
                + "Elis;01/01/2000\n"                 // linha 7: faltam campos
                + "ana souza;25/03/1990;\n");         // linha 8: repetida (nome sem diferenciar maiúsculas)
        ResultadoLeitura<PacienteCsv> r = ImportadorPacientes.ler(f, HOJE);
        assertEquals(1, r.validas().size());
        assertEquals(2, r.validas().get(0).numero());
        assertEquals(5, r.rejeitadas().size());
        assertEquals(4, r.rejeitadas().get(0).numero());
        assertTrue(r.rejeitadas().get(0).motivo().contains("Nome"));
        assertEquals(5, r.rejeitadas().get(1).numero());
        assertEquals(6, r.rejeitadas().get(2).numero());
        assertTrue(r.rejeitadas().get(2).motivo().contains("futuro"));
        assertEquals(7, r.rejeitadas().get(3).numero());
        assertTrue(r.rejeitadas().get(3).motivo().contains("3 campos"));
        assertEquals(8, r.rejeitadas().get(4).numero());
        assertTrue(r.rejeitadas().get(4).motivo().contains("repetido"));
        assertEquals(6, r.totalLido());
    }

    @Test
    void cabecalhoErradoOuArquivoVazioOuInexistenteSaoErrosDoArquivo() throws Exception {
        ArquivoInvalidoException e1 = assertThrows(ArquivoInvalidoException.class,
                () -> ImportadorPacientes.ler(arquivo("p.csv", "nome;nascimento\nAna;01/01/2000\n"), HOJE));
        assertTrue(e1.getMessage().contains("Cabeçalho inválido"));
        assertTrue(e1.getMessage().contains(ImportadorPacientes.CABECALHO));
        assertThrows(ArquivoInvalidoException.class, () -> ImportadorPacientes.ler(arquivo("p.csv", ""), HOJE));
        assertThrows(ArquivoInvalidoException.class,
                () -> ImportadorPacientes.ler(new File("/pasta/que/nao/existe/p.csv"), HOJE));
    }

    @Test
    void extensaoErradaEPastaSaoRejeitadas() throws Exception {
        ArquivoInvalidoException e = assertThrows(ArquivoInvalidoException.class,
                () -> ImportadorPacientes.ler(arquivo("p.txt", ImportadorPacientes.CABECALHO + "\n"), HOJE));
        assertTrue(e.getMessage().contains(".csv"));
        File pasta = Files.createTempDirectory("so-pasta").toFile();
        pasta.deleteOnExit();
        assertThrows(ArquivoInvalidoException.class, () -> ImportadorPacientes.ler(pasta, HOJE));
    }

    @Test
    void marcaBomDoExcelEIgnoradaENaoUtf8EhExplicado() throws Exception {
        File comBom = arquivo("p.csv", "﻿" + ImportadorPacientes.CABECALHO + "\nÁgata;01/01/2000;\n");
        assertEquals("Ágata", ImportadorPacientes.ler(comBom, HOJE).validas().get(0).valor().nome());

        File pasta = Files.createTempDirectory("latin1").toFile();
        pasta.deleteOnExit();
        File latin1 = new File(pasta, "p.csv");
        Files.write(latin1.toPath(), (ImportadorPacientes.CABECALHO + "\nJoão;01/01/2000;\n")
                .getBytes(StandardCharsets.ISO_8859_1));
        latin1.deleteOnExit();
        ArquivoInvalidoException e = assertThrows(ArquivoInvalidoException.class,
                () -> ImportadorPacientes.ler(latin1, HOJE));
        assertTrue(e.getMessage().contains("UTF-8"));
    }

    // ------------------------------------------------------------ leituras

    @Test
    void leiturasValidasAceitamVirgulaCamposVaziosEInstante() throws Exception {
        File f = arquivo("l.csv", ImportadorLeituras.CABECALHO + "\n"
                + "1;80;98;36,6;2026-12-01T08:00:00Z\n"
                + "2;;85;;\n"
                + "3;;;39.5;2026-12-01T08:10:00Z\n");
        ResultadoLeitura<LeituraCsv> r = ImportadorLeituras.ler(f);
        assertEquals(3, r.validas().size());
        LeituraCsv a = r.validas().get(0).valor();
        assertEquals(1L, a.pacienteId());
        assertEquals(80, a.frequencia());
        assertEquals(36.6, a.temperatura());
        assertEquals(Instant.parse("2026-12-01T08:00:00Z"), a.medidoEm());
        LeituraCsv b = r.validas().get(1).valor();
        assertNull(b.frequencia());
        assertEquals(85, b.saturacao());
        assertNull(b.medidoEm());
    }

    @Test
    void leiturasInvalidasSaoRejeitadasNosLimitesEFalhas() throws Exception {
        File f = arquivo("l.csv", ImportadorLeituras.CABECALHO + "\n"
                + "1;250;100;45;\n"                // linha 2: exatamente nos limites, vale
                + "1;251;;;\n"                     // linha 3: FC acima
                + "1;19;;;\n"                      // linha 4: FC abaixo
                + "1;;101;;\n"                     // linha 5: SpO2 acima
                + "1;;;45,1;\n"                    // linha 6: temperatura acima
                + "x;80;;;\n"                      // linha 7: id inválido
                + "0;80;;;\n"                      // linha 8: id zero
                + "1;;;;\n"                        // linha 9: nenhum sinal
                + "1;80;;;ontem\n"                 // linha 10: data inválida
                + "1;abc;;;\n"                     // linha 11: não numérico
                + "1;80;98;36\n"                   // linha 12: faltam campos
                + "1;250;100;45;\n");              // linha 13: repetida
        ResultadoLeitura<LeituraCsv> r = ImportadorLeituras.ler(f);
        assertEquals(1, r.validas().size());
        assertEquals(2, r.validas().get(0).numero());
        assertEquals(11, r.rejeitadas().size());
        assertTrue(r.rejeitadas().get(0).motivo().contains("Frequência cardíaca"));
        assertTrue(r.rejeitadas().get(2).motivo().contains("Saturação"));
        assertTrue(r.rejeitadas().get(3).motivo().contains("Temperatura"));
        assertTrue(r.rejeitadas().get(4).motivo().contains("paciente_id"));
        assertTrue(r.rejeitadas().get(6).motivo().contains("nenhum sinal"));
        assertTrue(r.rejeitadas().get(7).motivo().contains("medido_em"));
        assertTrue(r.rejeitadas().get(9).motivo().contains("5 campos"));
        assertTrue(r.rejeitadas().get(10).motivo().contains("repetida"));
    }

    @Test
    void leiturasComCabecalhoErradoSaoRejeitadas() throws Exception {
        assertThrows(ArquivoInvalidoException.class,
                () -> ImportadorLeituras.ler(arquivo("l.csv", "id;fc\n1;80\n")));
    }

    @Test
    void leiturasEstendidasComPaEPesoAlturaSaoLidasEValidamPa() throws Exception {
        File f = arquivo("l_ext.csv", ImportadorLeituras.CABECALHO_COMPLETO + "\n"
                + "1;75;98;36.5;2026-12-01T08:00:00Z;150;95;72,5;175\n"
                + "1;75;98;36.5;;90;130;;\n"
                + "1;75;98;36.5;;120;;;\n");
        ResultadoLeitura<LeituraCsv> r = ImportadorLeituras.ler(f);
        assertEquals(1, r.validas().size());
        LeituraCsv ok = r.validas().get(0).valor();
        assertEquals(150, ok.pressaoSistolica());
        assertEquals(95, ok.pressaoDiastolica());
        assertEquals(72.5, ok.pesoKg());
        assertEquals(175.0, ok.alturaCm());
        assertEquals(2, r.rejeitadas().size());
        assertTrue(r.rejeitadas().get(0).motivo().contains("diastólica"));
        assertTrue(r.rejeitadas().get(1).motivo().contains("juntas"));
    }
}
