package com.health.prontuario.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JButton;

/** Botão de ação principal da tela: formato pílula verde-petróleo com transição suave no hover. */
public class BotaoPrimario extends JButton {

    private float hover = 0f;

    public BotaoPrimario(String texto) {
        super(texto);
        setContentAreaFilled(false);
        setOpaque(false);
        setFocusPainted(false);
        setRolloverEnabled(true);
        setFont(Tema.escolherFonte(Font.BOLD, 14));
        setForeground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(9, 22, 9, 22));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        Animacoes.vincularHover(this, v -> this.hover = v);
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
        } else {
            fundo = Animacoes.misturar(Tema.PRIMARIA, Tema.PRIMARIA_ESCURA, hover);
        }
        int arc = Math.max(18, getHeight() - 1);
        g2.setColor(fundo);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
        if (isFocusOwner()) {   // anel de foco visível para quem navega pelo teclado
            g2.setColor(Tema.LIMA);
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, arc, arc);
        }
        g2.dispose();
        setForeground(isEnabled() ? Color.WHITE : new Color(0xF4F7F6));
        super.paintComponent(g);
    }
}
