package com.health.prontuario.ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.util.function.Consumer;
import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Componentes visuais e micro-animações leves em Swing:
 * transições de hover, pulso de telemetria, onda clínica animada (ECG) e fade entre telas.
 */
public final class Animacoes {

    private Animacoes() { }

    /** Interpola duas cores RGB/ARGB suavemente (t entre 0 e 1). */
    public static Color misturar(Color a, Color b, float t) {
        float k = Math.max(0f, Math.min(1f, t));
        int r = Math.round(a.getRed() + (b.getRed() - a.getRed()) * k);
        int g = Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * k);
        int bl = Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * k);
        int al = Math.round(a.getAlpha() + (b.getAlpha() - a.getAlpha()) * k);
        return new Color(r, g, bl, al);
    }

    /** Anima suavemente o progresso de hover (0f..1f) de um botão ao passar o mouse. */
    public static void vincularHover(AbstractButton btn, Consumer<Float> aoAtualizar) {
        final float[] estado = {0f, 0f}; // [atual, alvo]
        Timer timer = new Timer(16, null);
        timer.addActionListener(e -> {
            float diff = estado[1] - estado[0];
            if (Math.abs(diff) < 0.04f) {
                estado[0] = estado[1];
                timer.stop();
            } else {
                estado[0] += diff * 0.28f;
            }
            aoAtualizar.accept(estado[0]);
            btn.repaint();
        });
        btn.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                estado[1] = 1f;
                if (!timer.isRunning()) timer.start();
            }
            @Override public void mouseExited(MouseEvent e) {
                estado[1] = 0f;
                if (!timer.isRunning()) timer.start();
            }
        });
        btn.addHierarchyListener(e -> {
            if (!btn.isDisplayable() && timer.isRunning()) {
                timer.stop();
            }
        });
    }

    /** Indicador vivo com anel pulsante (ex.: monitoramento de alertas ou sessão ativa). */
    public static class PulsoIndicador extends JComponent {

        private final Color cor;
        private float fase = 0f;
        private final Timer timer;

        public PulsoIndicador(Color cor) {
            this.cor = cor;
            setPreferredSize(new Dimension(16, 16));
            setMinimumSize(new Dimension(16, 16));
            setMaximumSize(new Dimension(16, 16));
            setOpaque(false);
            this.timer = new Timer(33, e -> {
                fase = (fase + 0.035f) % 1f;
                repaint();
            });
        }

        @Override
        public void addNotify() {
            super.addNotify();
            timer.start();
        }

        @Override
        public void removeNotify() {
            timer.stop();
            super.removeNotify();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int cx = getWidth() / 2;
            int cy = getHeight() / 2;
            float raio = 3.5f + fase * 5.0f;
            int alpha = Math.max(0, Math.round((1f - fase) * 140));
            g2.setColor(new Color(cor.getRed(), cor.getGreen(), cor.getBlue(), alpha));
            g2.fillOval(Math.round(cx - raio), Math.round(cy - raio), Math.round(raio * 2), Math.round(raio * 2));
            g2.setColor(cor);
            g2.fillOval(cx - 3, cy - 3, 7, 7);
            g2.dispose();
        }
    }

    /** Painel com CardLayout que aplica um fade suave (160ms) ao alternar entre telas. */
    public static class PainelTransicao extends JPanel {

        private final CardLayout cards = new CardLayout();
        private float opacidadeOverlay = 0f;
        private final Timer timer;

        public PainelTransicao() {
            setLayout(cards);
            setBackground(Tema.FUNDO);
            this.timer = new Timer(16, null);
            this.timer.addActionListener(e -> {
                opacidadeOverlay -= 0.09f;
                if (opacidadeOverlay <= 0f) {
                    opacidadeOverlay = 0f;
                    timer.stop();
                }
                repaint();
            });
        }

        public void adicionarTela(String nome, Component painel) {
            add(painel, nome);
        }

        public void mostrarTela(String nome) {
            cards.show(this, nome);
            opacidadeOverlay = 0.55f;
            if (!timer.isRunning()) {
                timer.start();
            }
            repaint();
        }

        @Override
        public void removeNotify() {
            timer.stop();
            super.removeNotify();
        }

        @Override
        public void paint(Graphics g) {
            super.paint(g);
            if (opacidadeOverlay > 0.01f) {
                Graphics2D g2 = (Graphics2D) g.create();
                int alpha = Math.round(opacidadeOverlay * 255);
                g2.setColor(new Color(Tema.FUNDO.getRed(), Tema.FUNDO.getGreen(), Tema.FUNDO.getBlue(), alpha));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        }
    }

    /**
     * Painel lateral do Launcher com gradiente verde-petróleo, partículas suaves e onda clínica ECG animada.
     */
    public static class PainelHeroAnimado extends JPanel {

        private float tempo = 0f;
        private final Timer timer;

        public PainelHeroAnimado() {
            super(new BorderLayout());
            setOpaque(false);
            this.timer = new Timer(30, e -> {
                tempo += 0.04f;
                repaint();
            });
        }

        @Override
        public void addNotify() {
            super.addNotify();
            timer.start();
        }

        @Override
        public void removeNotify() {
            timer.stop();
            super.removeNotify();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();

            g2.setPaint(new GradientPaint(0, 0, Tema.PRIMARIA_ESCURA, w * 0.4f, h, Tema.PRIMARIA));
            g2.fillRoundRect(0, 0, w, h, 16, 16);
            g2.fillRect(Math.max(0, w - 16), 0, 16, h);

            // Halo ambiental suave em movimento contínuo
            int bx1 = (int) (w * 0.78 + Math.sin(tempo * 0.45) * 18);
            int by1 = (int) (h * 0.14 + Math.cos(tempo * 0.35) * 12);
            g2.setColor(new Color(212, 238, 139, 18));
            g2.fillOval(bx1 - 70, by1 - 70, 140, 140);

            int bx2 = (int) (w * 0.15 + Math.cos(tempo * 0.4) * 14);
            int by2 = (int) (h * 0.86 + Math.sin(tempo * 0.5) * 10);
            g2.setColor(new Color(255, 255, 255, 14));
            g2.fillOval(bx2 - 85, by2 - 85, 170, 170);

            // Onda de ECG sutil percorrendo a base
            int baseY = Math.round(h * 0.84f);
            Path2D.Double onda = new Path2D.Double();
            double desloc = (tempo * 42.0) % 120.0;
            for (int x = 0; x <= w; x += 2) {
                double fase = ((x - desloc) % 120.0 + 120.0) % 120.0;
                double dy = 0;
                if (fase >= 28 && fase < 36) dy = -4 * Math.sin((fase - 28) / 8.0 * Math.PI);
                else if (fase >= 46 && fase < 51) dy = 5 * Math.sin((fase - 46) / 5.0 * Math.PI);
                else if (fase >= 51 && fase < 59) dy = -22 * Math.sin((fase - 51) / 8.0 * Math.PI);
                else if (fase >= 59 && fase < 65) dy = 9 * Math.sin((fase - 59) / 6.0 * Math.PI);
                else if (fase >= 76 && fase < 90) dy = -6 * Math.sin((fase - 76) / 14.0 * Math.PI);
                if (x == 0) onda.moveTo(x, baseY + dy);
                else onda.lineTo(x, baseY + dy);
            }
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(new Color(212, 238, 139, 55));
            g2.draw(onda);

            g2.dispose();
            super.paintComponent(g);
        }
    }
}
