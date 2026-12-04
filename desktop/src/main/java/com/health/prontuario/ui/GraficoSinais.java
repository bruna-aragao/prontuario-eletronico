package com.health.prontuario.ui;

import com.health.prontuario.client.SinalDto;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.swing.ButtonGroup;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.Timer;

/**
 * Gráfico clínico interativo em Java2D para evolução temporal de FC, SpO₂, Pressão Arterial e IMC,
 * com faixa de referência fisiológica, tooltip ao passar o mouse e animação suave de varredura.
 */
public class GraficoSinais extends PainelCard {

    public enum Metrica {
        FC("FC (bpm)", 40, 160, 50, 120, new Color(0x0D5C63)),
        SPO2("SpO₂ (%)", 80, 100, 92, 100, new Color(0x0284C7)),
        PA("PA (mmHg)", 50, 200, 90, 139, new Color(0xDC2626)),
        IMC("IMC (kg/m²)", 14, 42, 18.5, 24.9, new Color(0x7C3AED));

        final String rotulo;
        final double min;
        final double max;
        final double refMin;
        final double refMax;
        final Color cor;

        Metrica(String rotulo, double min, double max, double refMin, double refMax, Color cor) {
            this.rotulo = rotulo;
            this.min = min;
            this.max = max;
            this.refMin = refMin;
            this.refMax = refMax;
            this.cor = cor;
        }
    }

    private record Ponto(String data, double valor, Double secundario, String dica) { }

    private Metrica metricaAtiva = Metrica.FC;
    private List<SinalDto> dadosBrutos = List.of();
    private final List<Ponto> pontos = new ArrayList<>();
    private final List<Point> coords = new ArrayList<>();
    private int hoverIndex = -1;
    private float progresso = 1f;
    private final Timer animacao;

    private final JPanel areaDesenho = new JPanel() {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            desenharGrafico((Graphics2D) g);
        }
    };

    public GraficoSinais() {
        super(new BorderLayout(8, 8), 12, 16);
        setAlignmentX(LEFT_ALIGNMENT);

        this.animacao = new Timer(16, null);
        this.animacao.addActionListener(e -> {
            progresso += 0.08f;
            if (progresso >= 1f) {
                progresso = 1f;
                animacao.stop();
            }
            areaDesenho.repaint();
        });

        JPanel topo = new JPanel(new BorderLayout(8, 0));
        topo.setOpaque(false);
        JLabel titulo = new JLabel("Evolução Clínica");
        titulo.setFont(Tema.escolherFonte(Font.BOLD, 15));
        titulo.setForeground(Tema.PRIMARIA_ESCURA);
        topo.add(titulo, BorderLayout.WEST);

        JPanel pills = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        pills.setOpaque(false);
        ButtonGroup grupo = new ButtonGroup();
        for (Metrica m : Metrica.values()) {
            JToggleButton btn = criarPill(m, m == metricaAtiva);
            grupo.add(btn);
            pills.add(btn);
        }
        topo.add(pills, BorderLayout.EAST);
        add(topo, BorderLayout.NORTH);

        areaDesenho.setOpaque(false);
        areaDesenho.setPreferredSize(new Dimension(0, 170));
        areaDesenho.setMinimumSize(new Dimension(0, 145));
        areaDesenho.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                atualizarHover(e.getPoint());
            }
        });
        areaDesenho.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent e) {
                if (hoverIndex != -1) {
                    hoverIndex = -1;
                    areaDesenho.setToolTipText(null);
                    areaDesenho.repaint();
                }
            }
        });
        add(areaDesenho, BorderLayout.CENTER);
    }

    private JToggleButton criarPill(Metrica m, boolean selecionada) {
        JToggleButton btn = new JToggleButton(m.rotulo, selecionada) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(isSelected() ? m.cor : new Color(0xEEF3F3));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 999, 999);
                g2.dispose();
                setForeground(isSelected() ? Color.WHITE : Tema.TEXTO_SUAVE);
                super.paintComponent(g);
            }
        };
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setFocusPainted(false);
        btn.setFont(Tema.escolherFonte(Font.BOLD, 11));
        btn.setBorder(javax.swing.BorderFactory.createEmptyBorder(5, 11, 5, 11));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addActionListener(e -> {
            this.metricaAtiva = m;
            recalcularPontos(true);
        });
        return btn;
    }

    public void definirDados(List<SinalDto> listaDesc) {
        this.dadosBrutos = listaDesc == null ? List.of() : new ArrayList<>(listaDesc);
        recalcularPontos(true);
    }

    private void recalcularPontos(boolean animar) {
        pontos.clear();
        hoverIndex = -1;
        List<SinalDto> cronologico = new ArrayList<>(dadosBrutos);
        Collections.reverse(cronologico);
        for (SinalDto s : cronologico) {
            String dt = Formatos.dataHora(s.medidoEm());
            switch (metricaAtiva) {
                case FC -> {
                    if (s.frequenciaCardiaca() != null) {
                        pontos.add(new Ponto(dt, s.frequenciaCardiaca(), null,
                                dt + "  •  FC: " + s.frequenciaCardiaca() + " bpm"));
                    }
                }
                case SPO2 -> {
                    if (s.saturacaoO2() != null) {
                        pontos.add(new Ponto(dt, s.saturacaoO2(), null,
                                dt + "  •  SpO₂: " + s.saturacaoO2() + " %"));
                    }
                }
                case PA -> {
                    if (s.pressaoSistolica() != null) {
                        Double dia = s.pressaoDiastolica() != null ? s.pressaoDiastolica().doubleValue() : null;
                        String desc = dia != null
                                ? s.pressaoSistolica() + "/" + s.pressaoDiastolica() + " mmHg"
                                : s.pressaoSistolica() + " mmHg";
                        pontos.add(new Ponto(dt, s.pressaoSistolica(), dia, dt + "  •  PA: " + desc));
                    }
                }
                case IMC -> {
                    if (s.imc() != null) {
                        pontos.add(new Ponto(dt, s.imc(), null,
                                dt + "  •  IMC: " + s.imc() + " kg/m²"));
                    }
                }
            }
        }
        if (pontos.size() > 20) {
            List<Ponto> recentes = new ArrayList<>(pontos.subList(pontos.size() - 20, pontos.size()));
            pontos.clear();
            pontos.addAll(recentes);
        }
        if (animar) {
            progresso = 0f;
            if (!animacao.isRunning()) animacao.start();
        } else {
            progresso = 1f;
            areaDesenho.repaint();
        }
    }

    private void atualizarHover(Point mouse) {
        int achado = -1;
        double melhorDist = 14.0;
        for (int i = 0; i < coords.size(); i++) {
            double d = coords.get(i).distance(mouse);
            if (d < melhorDist) {
                melhorDist = d;
                achado = i;
            }
        }
        if (achado != hoverIndex) {
            hoverIndex = achado;
            areaDesenho.setToolTipText(achado >= 0 && achado < pontos.size() ? pontos.get(achado).dica() : null);
            areaDesenho.repaint();
        }
    }

    private void desenharGrafico(Graphics2D g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = areaDesenho.getWidth();
        int h = areaDesenho.getHeight();
        int left = 42;
        int right = 18;
        int top = 12;
        int bottom = 24;
        int pw = Math.max(20, w - left - right);
        int ph = Math.max(20, h - top - bottom);

        coords.clear();
        if (pontos.isEmpty()) {
            g2.setColor(Tema.TEXTO_SUAVE);
            g2.setFont(Tema.escolherFonte(Font.PLAIN, 13));
            String msg = "Sem medições suficientes de " + metricaAtiva.rotulo + " para exibir o gráfico.";
            int sw = g2.getFontMetrics().stringWidth(msg);
            g2.drawString(msg, Math.max(12, (w - sw) / 2), h / 2 + 4);
            g2.dispose();
            return;
        }

        double min = metricaAtiva.min;
        double max = metricaAtiva.max;
        for (Ponto p : pontos) {
            min = Math.min(min, p.valor() - 5);
            if (p.secundario() != null) min = Math.min(min, p.secundario() - 5);
            max = Math.max(max, p.valor() + 8);
        }

        // Faixa fisiológica de referência
        int yRefTop = valorParaY(Math.min(max, metricaAtiva.refMax), min, max, top, ph);
        int yRefBot = valorParaY(Math.max(min, metricaAtiva.refMin), min, max, top, ph);
        g2.setColor(new Color(13, 92, 99, 18));
        g2.fillRect(left, yRefTop, pw, Math.max(1, yRefBot - yRefTop));

        // Grade horizontal + rótulos eixo Y
        g2.setFont(Tema.escolherFonte(Font.PLAIN, 10));
        for (int i = 0; i <= 4; i++) {
            double v = min + (max - min) * i / 4.0;
            int y = valorParaY(v, min, max, top, ph);
            g2.setColor(Tema.BORDA);
            g2.drawLine(left, y, left + pw, y);
            g2.setColor(Tema.TEXTO_SUAVE);
            g2.drawString(String.valueOf(Math.round(v)), 4, y + 4);
        }

        int n = pontos.size();
        for (int i = 0; i < n; i++) {
            int x = n == 1 ? left + pw / 2 : left + Math.round((float) i * pw / (n - 1));
            int y = valorParaY(pontos.get(i).valor(), min, max, top, ph);
            coords.add(new Point(x, y));
        }

        int clipW = Math.round(pw * progresso) + left + 12;
        g2.setClip(0, 0, clipW, h);

        if (n >= 2) {
            Path2D.Double area = new Path2D.Double();
            Path2D.Double linha = new Path2D.Double();
            for (int i = 0; i < n; i++) {
                Point pt = coords.get(i);
                if (i == 0) {
                    area.moveTo(pt.x, top + ph);
                    area.lineTo(pt.x, pt.y);
                    linha.moveTo(pt.x, pt.y);
                } else {
                    area.lineTo(pt.x, pt.y);
                    linha.lineTo(pt.x, pt.y);
                }
            }
            area.lineTo(coords.get(n - 1).x, top + ph);
            area.closePath();

            Color c = metricaAtiva.cor;
            g2.setPaint(new GradientPaint(0, top, new Color(c.getRed(), c.getGreen(), c.getBlue(), 60),
                    0, top + ph, new Color(c.getRed(), c.getGreen(), c.getBlue(), 4)));
            g2.fill(area);

            g2.setColor(c);
            g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(linha);

            if (metricaAtiva == Metrica.PA) {
                Path2D.Double linhaDia = new Path2D.Double();
                boolean iniciou = false;
                for (int i = 0; i < n; i++) {
                    Double dia = pontos.get(i).secundario();
                    if (dia != null) {
                        int yDia = valorParaY(dia, min, max, top, ph);
                        if (!iniciou) {
                            linhaDia.moveTo(coords.get(i).x, yDia);
                            iniciou = true;
                        } else {
                            linhaDia.lineTo(coords.get(i).x, yDia);
                        }
                    }
                }
                if (iniciou) {
                    g2.setColor(new Color(0xF59E0B));
                    g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.draw(linhaDia);
                }
            }
        }

        for (int i = 0; i < n; i++) {
            Point pt = coords.get(i);
            boolean destaque = (i == hoverIndex);
            double r = destaque ? 5.5 : 3.8;
            if (destaque) {
                g2.setColor(new Color(metricaAtiva.cor.getRed(), metricaAtiva.cor.getGreen(), metricaAtiva.cor.getBlue(), 55));
                g2.fill(new Ellipse2D.Double(pt.x - 9, pt.y - 9, 18, 18));
            }
            g2.setColor(Color.WHITE);
            g2.fill(new Ellipse2D.Double(pt.x - r - 1, pt.y - r - 1, (r + 1) * 2, (r + 1) * 2));
            g2.setColor(metricaAtiva.cor);
            g2.fill(new Ellipse2D.Double(pt.x - r, pt.y - r, r * 2, r * 2));
        }

        g2.setClip(null);
        // Rótulos de data no início e no fim
        g2.setFont(Tema.escolherFonte(Font.PLAIN, 10));
        g2.setColor(Tema.TEXTO_SUAVE);
        String primeiro = pontos.get(0).data();
        g2.drawString(primeiro, left, h - 5);
        if (n > 1) {
            String ultimo = pontos.get(n - 1).data();
            int sw = g2.getFontMetrics().stringWidth(ultimo);
            g2.drawString(ultimo, Math.max(left + 80, left + pw - sw), h - 5);
        }
        g2.dispose();
    }

    private static int valorParaY(double val, double min, double max, int top, int ph) {
        double ratio = (val - min) / Math.max(1e-6, max - min);
        ratio = Math.max(0.0, Math.min(1.0, ratio));
        return top + ph - (int) Math.round(ratio * ph);
    }
}
