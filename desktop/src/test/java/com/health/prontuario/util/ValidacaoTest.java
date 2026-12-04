package com.health.prontuario.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ValidacaoTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 3);

    @Test
    void dataValidaEhConvertida() {
        assertEquals(LocalDate.of(1990, 3, 25), Validacao.dataNascimento("25/03/1990", HOJE));
        assertEquals(HOJE, Validacao.dataNascimento(" 03/12/2026 ", HOJE));   // limite: hoje vale
    }

    @Test
    void dataInvalidaOuFuturaOuVaziaGeraMensagemClara() {
        IllegalArgumentException formato = assertThrows(IllegalArgumentException.class,
                () -> Validacao.dataNascimento("31/02/1990", HOJE));
        assertTrue(formato.getMessage().contains("dd/mm/aaaa"));
        assertThrows(IllegalArgumentException.class, () -> Validacao.dataNascimento("1990-03-25", HOJE));
        assertThrows(IllegalArgumentException.class, () -> Validacao.dataNascimento("04/12/2026", HOJE));
        assertThrows(IllegalArgumentException.class, () -> Validacao.dataNascimento("  ", HOJE));
    }

    @Test
    void inteiroNosLimitesEhAceito() {
        assertEquals(20, Validacao.inteiro("Frequência cardíaca", "20", 20, 250, "bpm"));
        assertEquals(250, Validacao.inteiro("Frequência cardíaca", "250", 20, 250, "bpm"));
        assertNull(Validacao.inteiro("Frequência cardíaca", "  ", 20, 250, "bpm"));
    }

    @Test
    void inteiroForaDoLimiteOuNaoNumericoCitaOCampo() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> Validacao.inteiro("Saturação de O₂", "101", 50, 100, "%"));
        assertTrue(e.getMessage().startsWith("Saturação de O₂"));
        assertTrue(e.getMessage().contains("50") && e.getMessage().contains("100"));
        assertThrows(IllegalArgumentException.class, () -> Validacao.inteiro("FC", "abc", 20, 250, "bpm"));
        assertThrows(IllegalArgumentException.class, () -> Validacao.inteiro("FC", "19", 20, 250, "bpm"));
        assertThrows(IllegalArgumentException.class, () -> Validacao.inteiro("FC", "80.5", 20, 250, "bpm"));
    }

    @Test
    void decimalAceitaVirgulaEPontoERejeitaInvalidos() {
        assertEquals(38.5, Validacao.decimal("Temperatura", "38,5", 30.0, 45.0, "°C"));
        assertEquals(38.5, Validacao.decimal("Temperatura", "38.5", 30.0, 45.0, "°C"));
        assertEquals(45.0, Validacao.decimal("Temperatura", "45", 30.0, 45.0, "°C"));
        assertNull(Validacao.decimal("Temperatura", "", 30.0, 45.0, "°C"));
        assertThrows(IllegalArgumentException.class, () -> Validacao.decimal("Temperatura", "45,1", 30.0, 45.0, "°C"));
        assertThrows(IllegalArgumentException.class, () -> Validacao.decimal("Temperatura", "NaN", 30.0, 45.0, "°C"));
        assertThrows(IllegalArgumentException.class, () -> Validacao.decimal("Temperatura", "Infinity", 30.0, 45.0, "°C"));
        assertThrows(IllegalArgumentException.class, () -> Validacao.decimal("Temperatura", "quente", 30.0, 45.0, "°C"));
    }

    @Test
    void obrigatorioRemoveEspacosEExigeValor() {
        assertEquals("Ana", Validacao.obrigatorio("Nome", "  Ana "));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> Validacao.obrigatorio("Nome", "   "));
        assertEquals("Nome é obrigatório.", e.getMessage());
        assertThrows(IllegalArgumentException.class, () -> Validacao.obrigatorio("Nome", null));
    }

    @Test
    void loginEhNormalizadoOuRecusado() {
        assertEquals("bruna", Validacao.login("  Bruna "));          // normal
        assertEquals("abc", Validacao.login("abc"));                  // limite: 3 caracteres
        assertEquals(30, Validacao.login("a".repeat(30)).length());   // limite: 30 caracteres
        assertThrows(IllegalArgumentException.class, () -> Validacao.login("ab"));
        assertThrows(IllegalArgumentException.class, () -> Validacao.login("a".repeat(31)));
        assertThrows(IllegalArgumentException.class, () -> Validacao.login("maria silva"));
        assertThrows(IllegalArgumentException.class, () -> Validacao.login(null));
    }

    @Test
    void senhaNovaExigeTamanhoEConfirmacao() {
        assertEquals("abc123", Validacao.senhaNova("abc123", "abc123"));   // limite: 6 caracteres
        assertEquals(72, Validacao.senhaNova("x".repeat(72), "x".repeat(72)).length());
        assertThrows(IllegalArgumentException.class, () -> Validacao.senhaNova("abc12", "abc12"));
        assertThrows(IllegalArgumentException.class, () -> Validacao.senhaNova("x".repeat(73), "x".repeat(73)));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> Validacao.senhaNova("abc123", "abc124"));
        assertTrue(e.getMessage().contains("confirmação"));
    }

    @Test
    void dataHoraFuturaAceitaFuturoELimiteRecusaPassadoEFormatoErrado() {
        java.time.LocalDateTime agora = java.time.LocalDateTime.of(2026, 12, 3, 10, 0);
        assertEquals(java.time.LocalDateTime.of(2026, 12, 10, 14, 30), Validacao.dataHoraFutura("10/12/2026", "14:30", agora));
        assertEquals(agora, Validacao.dataHoraFutura("03/12/2026", "10:00", agora));    // limite: agora mesmo vale
        IllegalArgumentException passado = assertThrows(IllegalArgumentException.class,
                () -> Validacao.dataHoraFutura("03/12/2026", "09:59", agora));
        assertTrue(passado.getMessage().contains("futuras"));
        assertTrue(assertThrows(IllegalArgumentException.class,
                () -> Validacao.dataHoraFutura("31/02/2027", "10:00", agora)).getMessage().contains("dd/mm/aaaa"));
        assertTrue(assertThrows(IllegalArgumentException.class,
                () -> Validacao.dataHoraFutura("10/12/2026", "25:00", agora)).getMessage().contains("hh:mm"));
        assertThrows(IllegalArgumentException.class, () -> Validacao.dataHoraFutura(null, null, agora));
    }
}
