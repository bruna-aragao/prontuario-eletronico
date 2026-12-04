package com.health.prontuario.ui;

import java.awt.Component;
import javax.swing.JOptionPane;

public final class Mensagens {

    private Mensagens() { }

    public static void erro(Component pai, String texto) {
        JOptionPane.showMessageDialog(pai, texto, "Atenção", JOptionPane.ERROR_MESSAGE);
    }

    public static void info(Component pai, String texto) {
        JOptionPane.showMessageDialog(pai, texto, "Pronto", JOptionPane.INFORMATION_MESSAGE);
    }
}
