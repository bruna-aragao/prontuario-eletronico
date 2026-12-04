package com.health.prontuario.files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

class CsvTest {

    @Test
    void divideCamposSimplesEVazios() {
        assertEquals(List.of("a", "b", "c"), Csv.dividir("a;b;c"));
        assertEquals(List.of("a", "", "c"), Csv.dividir("a;;c"));
        assertEquals(List.of("", ""), Csv.dividir(";"));
        assertEquals(List.of(""), Csv.dividir(""));
    }

    @Test
    void camposComAspasPodemTerSeparadorEAspasInternas() {
        assertEquals(List.of("Silva; Ana", "diz \"oi\"", "x"), Csv.dividir("\"Silva; Ana\";\"diz \"\"oi\"\"\";x"));
    }

    @Test
    void aspasErradasSaoRejeitadas() {
        assertThrows(IllegalArgumentException.class, () -> Csv.dividir("\"aberta;b"));
        assertThrows(IllegalArgumentException.class, () -> Csv.dividir("ab\"c;d"));
        assertThrows(IllegalArgumentException.class, () -> Csv.dividir("\"ab\"c;d"));
    }

    @Test
    void escaparProtegeSeparadorAspasEQuebrasDeLinha() {
        assertEquals("simples", Csv.escapar("simples"));
        assertEquals("\"a;b\"", Csv.escapar("a;b"));
        assertEquals("\"diz \"\"oi\"\"\"", Csv.escapar("diz \"oi\""));
        assertEquals("linha1 linha2", Csv.escapar("linha1\nlinha2"));
        assertEquals("", Csv.escapar(null));
    }

    @Test
    void escreverELerDevolveOsMesmosValores() {
        String[] original = {"Maria; \"Mimi\" Souza", "", "36,5", "ç ã é"};
        assertEquals(List.of(original), Csv.dividir(Csv.juntar(original)));
    }
}
