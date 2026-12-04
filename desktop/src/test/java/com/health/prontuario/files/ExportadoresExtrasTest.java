package com.health.prontuario.files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.health.prontuario.client.AgendamentoDto;
import com.health.prontuario.client.RegistroDto;
import java.io.File;
import java.nio.file.Files;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class ExportadoresExtrasTest {

    @Test
    void csvProtegeContraFormulaInjection() {
        assertEquals("'=CMD()", Csv.escapar("=CMD()"));
        assertEquals("'+1+1", Csv.escapar("+1+1"));
        assertEquals("'-2+3", Csv.escapar("-2+3"));
        assertEquals("'@SUM(A1:A2)", Csv.escapar("@SUM(A1:A2)"));
    }

    @Test
    void exportaHistoricoEAgendaComBom() throws Exception {
        File pasta = Files.createTempDirectory("exp_extras").toFile();
        pasta.deleteOnExit();

        File hist = new File(pasta, "historico.csv");
        int nHist = ExportadorHistorico.exportar(List.of(
                new RegistroDto(1L, "RECEITA", "Paracetamol", "750mg 8/8h", null, "arthur",
                        Instant.parse("2026-12-04T10:00:00Z"), "Nota confidencial", null, null)),
                false, hist);
        assertEquals(1, nHist);
        String conteudoHist = Files.readString(hist.toPath());
        assertTrue(conteudoHist.contains("Paracetamol"));
        assertTrue(!conteudoHist.contains("Nota confidencial"));

        File ag = new File(pasta, "agenda.csv");
        int nAg = ExportadorAgenda.exportar(List.of(
                new AgendamentoDto(10L, 1L, "Paciente Teste", "CONSULTA", "Cardiologia",
                        LocalDateTime.of(2026, 12, 10, 14, 0))),
                ag);
        assertEquals(1, nAg);
        assertTrue(Files.readString(ag.toPath()).contains("Cardiologia"));

        File pdf = new File(pasta, "receita.pdf");
        int nPdf = ExportadorPdf.exportar("Mariana Silva", List.of(
                new RegistroDto(1L, "RECEITA", "Dipirona 500mg", "1 comp a cada 6h", null, "arthur",
                        Instant.parse("2026-12-04T10:00:00Z"), "Nota confidencial", null, null)),
                false, pdf);
        assertEquals(1, nPdf);
        String pdfTexto = Files.readString(pdf.toPath());
        assertTrue(pdfTexto.startsWith("%PDF-1.4"));
        assertTrue(pdfTexto.contains("Mariana Silva"));
        assertTrue(!pdfTexto.contains("Nota confidencial"));
        assertTrue(pdfTexto.contains("%%EOF"));
    }
}
