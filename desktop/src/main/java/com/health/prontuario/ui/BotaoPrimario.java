package com.health.prontuario.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JButton;

/** Botão de ação principal da tela: preenchido, com cantos arredondados e anel de foco. */
public class BotaoPrimario extends JButton {

    public BotaoPrimario(String texto) {
        super(texto);
        setContentAreaFilled(false);
        setOpaque(false);
        setFocusPainted(false);
        setRolloverEnabled(true);
        setFont(Tema.escolherFonte(Font.BOLD, 14));
        setForeground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(8, 20, 8, 20));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color fundo;
        if (!isEnabled()) {
            fundo = new Color(0xB9C7C6);
        } else if (getModel().isPressed()) {
            fundo = Tema.PRIMARIA_ESCURA.darker();
        } else if (getModel().isRollover()) {
            fundo = Tema.PRIMARIA_ESCURA;
        } else {
            fundo = Tema.PRIMARIA;
        }
        g2.setColor(fundo);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
        if (isFocusOwner()) {   // anel de foco visível para quem navega pelo teclado
            g2.setColor(new Color(0x2FB3AB));
            g2.setStroke(new java.awt.BasicStroke(2f));
            g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 12, 12);
        }
        g2.dispose();
        setForeground(isEnabled() ? Color.WHITE : new Color(0xF4F8F8));
        super.paintComponent(g);
    }
}
