package com.health.prontuario.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JPanel;

/** Cartão branco arredondado com sombra suave e borda sutil (estilo visual PLLAN). */
public class PainelCard extends JPanel {

    private static final int RAIO = 16;
    private Color corFundo;
    private Color corBorda;

    public PainelCard(LayoutManager layout) {
        this(layout, 18, 20, Tema.CARD, Tema.BORDA);
    }

    public PainelCard(LayoutManager layout, int padVertical, int padHorizontal) {
        this(layout, padVertical, padHorizontal, Tema.CARD, Tema.BORDA);
    }

    public PainelCard(LayoutManager layout, int padVertical, int padHorizontal, Color corFundo, Color corBorda) {
        super(layout);
        this.corFundo = corFundo;
        this.corBorda = corBorda;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(padVertical, padHorizontal, padVertical + 3, padHorizontal));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        // Sombra suave na base do card
        g2.setColor(Tema.SOMBRA);
        g2.fillRoundRect(1, 3, Math.max(0, w - 3), Math.max(0, h - 4), RAIO, RAIO);
        // Corpo branco do card
        g2.setColor(corFundo);
        g2.fillRoundRect(0, 0, Math.max(0, w - 2), Math.max(0, h - 4), RAIO, RAIO);
        // Borda fina
        g2.setColor(corBorda);
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(0, 0, Math.max(0, w - 2), Math.max(0, h - 4), RAIO, RAIO);
        g2.dispose();
        super.paintComponent(g);
    }

    /** Atualiza dinamicamente fundo e borda do card (ex.: faixa de alergia). */
    public void definirCores(Color corFundo, Color corBorda) {
        this.corFundo = corFundo;
        this.corBorda = corBorda;
        repaint();
    }
}
