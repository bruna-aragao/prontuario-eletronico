package com.health.prontuario.ui;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** Formatação de datas e horas para a tela (fuso do computador do usuário). */
public final class Formatos {

    private static final DateTimeFormatter DATA_HORA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter HORA =
            DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());

    private Formatos() { }

    public static String dataHora(Instant i) {
        return i == null ? "" : DATA_HORA.format(i);
    }

    public static String hora(Instant i) {
        return i == null ? "" : HORA.format(i);
    }

    public static String vazioSeNulo(String s) {
        return s == null ? "" : s;
    }
}
