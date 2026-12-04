package com.health.prontuario.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import javax.swing.UIManager;
import javax.swing.UIManager.LookAndFeelInfo;
import javax.swing.plaf.FontUIResource;

/**
 * Identidade visual do sistema: nome, cores, fonte e ícone, num só lugar.
 * Para mudar o visual, altere as constantes abaixo.
 */
public final class Tema {

    public static final String NOME = "Prontuário Eletrônico";
    public static final String SUBTITULO = "Triagem simulada | dados fictícios";

    public static final Color PRIMARIA = new Color(0x0B7A75);
    public static final Color PRIMARIA_ESCURA = new Color(0x075E5A);
    public static final Color PRIMARIA_CLARA = new Color(0xE3F2F1);
    public static final Color FUNDO = new Color(0xF4F8F8);
    public static final Color TEXTO = new Color(0x1F2933);
    public static final Color TEXTO_SUAVE = new Color(0x52606D);
    public static final Color BORDA = new Color(0xD5E0E0);
    public static final Color ERRO = new Color(0xB00020);

    private static final int TAMANHO_FONTE = 14;

    private Tema() { }

    /** Aplica cores, fonte e visual (Nimbus) em todas as telas. Chamar antes de criar janelas. */
    public static void instalar() {
        UIManager.put("nimbusBase", PRIMARIA_ESCURA);
        UIManager.put("nimbusBlueGrey", new Color(0x7A9A98));
        UIManager.put("control", FUNDO);
        UIManager.put("nimbusLightBackground", Color.WHITE);
        UIManager.put("nimbusSelectionBackground", PRIMARIA);
        UIManager.put("nimbusFocus", new Color(0x2FB3AB));
        UIManager.put("text", TEXTO);
        UIManager.put("Table.alternateRowColor", new Color(0xF0F7F7));
        UIManager.put("defaultFont", new FontUIResource(escolherFonte(Font.PLAIN, TAMANHO_FONTE)));
        try {
            for (LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    return;
                }
            }
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // segue com o visual padrão do Swing
        }
    }

    /** Segoe UI no Windows; nas demais plataformas, a fonte sans-serif padrão. */
    public static Font escolherFonte(int estilo, float tamanho) {
        boolean temSegoe = Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getAvailableFontFamilyNames()).contains("Segoe UI");
        return new Font(temSegoe ? "Segoe UI" : Font.SANS_SERIF, estilo, Math.round(tamanho));
    }

    /** Ícone do sistema (cruz branca sobre círculo verde-azulado), desenhado por código. */
    public static BufferedImage icone(int tamanho) {
        BufferedImage img = new BufferedImage(tamanho, tamanho, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillOval(0, 0, tamanho, tamanho);
        int margem = Math.max(1, tamanho / 16);
        g.setColor(PRIMARIA);
        g.fillOval(margem, margem, tamanho - 2 * margem, tamanho - 2 * margem);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(Math.max(2f, tamanho / 6f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int c = tamanho / 2;
        int r = Math.round(tamanho * 0.22f);
        g.drawLine(c - r, c, c + r, c);
        g.drawLine(c, c - r, c, c + r);
        g.dispose();
        return img;
    }
}
