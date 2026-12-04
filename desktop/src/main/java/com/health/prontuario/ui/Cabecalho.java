package com.health.prontuario.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Faixa de topo com ícone, nome do sistema e (opcionalmente) quem está logado. */
public class Cabecalho extends JPanel {

    /** @param usuario texto à direita (ex.: "medico | MEDICO"); null para não mostrar. */
    public Cabecalho(String usuario, int altura) {
        super(new BorderLayout(14, 0));
        setOpaque(false);
        int vertical = Math.max(8, (altura - 40) / 2);
        setBorder(BorderFactory.createEmptyBorder(vertical, 20, vertical, 20));

        JLabel icone = new JLabel(new ImageIcon(Tema.icone(40)));
        icone.getAccessibleContext().setAccessibleName("Ícone do sistema");
        add(icone, BorderLayout.WEST);

        JLabel nome = new JLabel(Tema.NOME);
        nome.setFont(Tema.escolherFonte(Font.BOLD, 20));
        nome.setForeground(Color.WHITE);
        JLabel sub = new JLabel(Tema.SUBTITULO);
        sub.setFont(Tema.escolherFonte(Font.PLAIN, 12));
        sub.setForeground(new Color(0xCDEBE8));
        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        textos.add(Box.createVerticalGlue());
        textos.add(nome);
        textos.add(sub);
        textos.add(Box.createVerticalGlue());
        add(textos, BorderLayout.CENTER);

        if (usuario != null) {
            JLabel quem = new JLabel(usuario);
            quem.setFont(Tema.escolherFonte(Font.BOLD, 13));
            quem.setForeground(Color.WHITE);
            add(quem, BorderLayout.EAST);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setPaint(new GradientPaint(0, 0, Tema.PRIMARIA_ESCURA, getWidth(), 0, Tema.PRIMARIA));
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.dispose();
        super.paintComponent(g);
    }
}
