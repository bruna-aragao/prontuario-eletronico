package com.health.prontuario.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Cabeçalho institucional moderno no estilo visual PLLAN:
 * faixa superior verde-limão suave seguida de banner em gradiente verde-petróleo.
 */
public class Cabecalho extends JPanel {

    private JLabel labelUsuario;

    public Cabecalho(String usuario, int altura) {
        super(new BorderLayout());
        setOpaque(false);

        JPanel faixaLima = new JPanel(new BorderLayout());
        faixaLima.setBackground(Tema.LIMA);
        faixaLima.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.LIMA_ESCURA),
                BorderFactory.createEmptyBorder(5, 20, 5, 20)));

        JLabel marcaTopo = new JLabel("PLATAFORMA DE SAÚDE  •  PRONTUÁRIO ELETRÔNICO");
        marcaTopo.setFont(Tema.escolherFonte(Font.BOLD, 11));
        marcaTopo.setForeground(Tema.ESCURO);
        faixaLima.add(marcaTopo, BorderLayout.WEST);

        JLabel infoTopo = new JLabel(usuario != null ? "Sessão autenticada" : "Portal de Acesso Seguro");
        infoTopo.setFont(Tema.escolherFonte(Font.BOLD, 11));
        infoTopo.setForeground(Tema.PRIMARIA_ESCURA);
        if (usuario != null) {
            JPanel dirTopo = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 6, 0));
            dirTopo.setOpaque(false);
            dirTopo.add(new Animacoes.PulsoIndicador(Tema.PRIMARIA));
            dirTopo.add(infoTopo);
            faixaLima.add(dirTopo, BorderLayout.EAST);
        } else {
            faixaLima.add(infoTopo, BorderLayout.EAST);
        }

        JPanel banner = new JPanel(new BorderLayout(14, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setPaint(new GradientPaint(0, 0, Tema.PRIMARIA_ESCURA, getWidth(), 0, Tema.PRIMARIA));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        banner.setOpaque(false);
        int vertical = Math.max(10, (altura - 40) / 2);
        banner.setBorder(BorderFactory.createEmptyBorder(vertical, 20, vertical, 20));

        JLabel icone = new JLabel(new ImageIcon(Tema.icone(42)));
        icone.getAccessibleContext().setAccessibleName("Ícone do sistema");
        banner.add(icone, BorderLayout.WEST);

        JLabel nome = new JLabel(Tema.NOME);
        nome.setFont(Tema.escolherFonte(Font.BOLD, 21));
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
        banner.add(textos, BorderLayout.CENTER);

        if (usuario != null) {
            JLabel quem = new JLabel(usuario) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(255, 255, 255, 36));
                    int arc = Math.max(16, getHeight());
                    g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            quem.setOpaque(false);
            quem.setFont(Tema.escolherFonte(Font.BOLD, 13));
            quem.setForeground(Color.WHITE);
            quem.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
            this.labelUsuario = quem;
            JPanel direita = new JPanel(new java.awt.GridBagLayout());
            direita.setOpaque(false);
            direita.add(quem);
            banner.add(direita, BorderLayout.EAST);
        }

        add(faixaLima, BorderLayout.NORTH);
        add(banner, BorderLayout.CENTER);
    }

    /** Atualiza em tempo real o nome exibido na pílula do cabeçalho após edição do perfil. */
    public void definirUsuario(String texto) {
        if (labelUsuario != null) {
            labelUsuario.setText(texto);
        }
    }
}
