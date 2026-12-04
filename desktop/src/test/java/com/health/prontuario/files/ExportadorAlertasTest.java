package com.health.prontuario.files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.health.prontuario.client.AlertaDto;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class ExportadorAlertasTest {

    private static File novaPasta() throws Exception {
        File pasta = Files.createTempDirectory("exportacao").toFile();
        pasta.deleteOnExit();
        return pasta;
    }

    private static AlertaDto alerta(long id, String justificativa) {
        return new AlertaDto(id, 7, "Ana; \"Mimi\" Souza", "LIMITES_VITAIS", "ALTA", justificativa,
                Instant.parse("2026-12-04T00:15:04Z"));
    }

    @Test
    void exportaComBomCabecalhoEPodeSerLidoDeVolta() throws Exception {
        File destino = new File(novaPasta(), "alertas.csv");
        int n = ExportadorAlertas.exportar(List.of(
                alerta(2, "Saturação 85% abaixo de 90%"),
                alerta(1, "Temperatura 40,1 °C; frequência 130 bpm")), destino);
        assertEquals(2, n);

        byte[] bytes = Files.readAllBytes(destino.toPath());
        assertEquals((byte) 0xEF, bytes[0]);                     // marca BOM do UTF-8
        String texto = new String(bytes, StandardCharsets.UTF_8);
        assertTrue(texto.startsWith("﻿" + ExportadorAlertas.CABECALHO));

        // o próprio importador de texto lê o arquivo (BOM removido) e o separador dentro das aspas é preservado
        List<String> linhas = ArquivoTexto.lerLinhas(destino);
        assertEquals(3, linhas.size());
        ArquivoTexto.conferirCabecalho(linhas, ExportadorAlertas.CABECALHO);
        List<String> campos = Csv.dividir(linhas.get(2));
        assertEquals("1", campos.get(0));
        assertEquals("Ana; \"Mimi\" Souza", campos.get(2));
        assertEquals("Temperatura 40,1 °C; frequência 130 bpm", campos.get(5));
        assertEquals("2026-12-04T00:15:04Z", campos.get(6));
    }

    @Test
    void listaVaziaGeraSoOCabecalho() throws Exception {
        File destino = new File(novaPasta(), "vazio.csv");
        assertEquals(0, ExportadorAlertas.exportar(List.of(), destino));
        assertEquals(1, Files.readAllLines(destino.toPath()).size());
    }

    @Test
    void destinoInvalidoGeraMensagemClara() throws Exception {
        ArquivoInvalidoException e = assertThrows(ArquivoInvalidoException.class,
                () -> ExportadorAlertas.exportar(List.of(), new File("/pasta/que/nao/existe/a.csv")));
        assertTrue(e.getMessage().contains("pasta de destino"));
        File pasta = novaPasta();
        assertThrows(ArquivoInvalidoException.class, () -> ExportadorAlertas.exportar(List.of(), pasta));
        assertThrows(ArquivoInvalidoException.class, () -> ExportadorAlertas.exportar(List.of(), null));
    }
}
