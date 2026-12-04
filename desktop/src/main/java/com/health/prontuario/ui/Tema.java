package com.health.prontuario.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.FlatLightLaf;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.plaf.FontUIResource;
import javax.swing.text.JTextComponent;

/**
 * Identidade visual moderna do Prontuário Eletrônico baseada em FlatLaf + Paleta PLLAN.
 */
public final class Tema {

    public static final String NOME = "Prontuário Eletrônico";
    public static final String SUBTITULO = "Gestão Clínica Integrada • Acesso Seguro";

    public static final Color LIMA = new Color(0xD4EE8B);
    public static final Color LIMA_ESCURA = new Color(0xB8D964);
    public static final Color PRIMARIA = new Color(0x0D5C63);
    public static final Color PRIMARIA_ESCURA = new Color(0x08474D);
    public static final Color PRIMARIA_CLARA = new Color(0xE6F3F3);
    public static final Color ESCURO = new Color(0x1E293B);
    public static final Color ESCURO_HOVER = new Color(0x0F172A);
    public static final Color FUNDO = new Color(0xF4F7F6);
    public static final Color CARD = Color.WHITE;
    public static final Color TEXTO = new Color(0x1E293B);
    public static final Color TEXTO_SUAVE = new Color(0x52606D);
    public static final Color BORDA = new Color(0xDCE5E5);
    public static final Color SOMBRA = new Color(0xE2EBEB);
    public static final Color ERRO = new Color(0xC62828);
    public static final Color ALERTA_FUNDO = new Color(0xFEF2F2);
    public static final Color ALERTA_BORDA = new Color(0xDC2626);
    public static final Color AVISO_FUNDO = new Color(0xFFFBEB);
    public static final Color AVISO_BORDA = new Color(0xF59E0B);

    private static final int TAMANHO_FONTE = 14;

    private Tema() { }

    /** Instala o tema moderno FlatLaf com cantos arredondados e cores consistentes. */
    public static void instalar() {
        FlatLightLaf.setup();
        UIManager.put("defaultFont", new FontUIResource(escolherFonte(Font.PLAIN, TAMANHO_FONTE)));
        UIManager.put("Panel.background", FUNDO);
        UIManager.put("Component.arc", 10);
        UIManager.put("Button.arc", 999);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.focusColor", PRIMARIA);
        UIManager.put("TextField.background", CARD);
        UIManager.put("PasswordField.background", CARD);
        UIManager.put("PasswordField.showRevealButton", true);
        UIManager.put("ComboBox.background", CARD);
        UIManager.put("ScrollBar.width", 8);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("Table.alternateRowColor", new Color(0xF6FAFA));
        UIManager.put("Table.selectionBackground", PRIMARIA_CLARA);
        UIManager.put("Table.selectionForeground", PRIMARIA_ESCURA);
    }

    public static Font escolherFonte(int estilo, float tamanho) {
        String[] fontes = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        String escolhida = Font.SANS_SERIF;
        for (String candidata : new String[] {"Inter", "SF Pro Text", "Segoe UI"}) {
            if (Arrays.asList(fontes).contains(candidata)) {
                escolhida = candidata;
                break;
            }
        }
        return new Font(escolhida, estilo, Math.round(tamanho));
    }

    public static Border bordaCampo() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDA, 1, true),
                BorderFactory.createEmptyBorder(7, 11, 7, 11));
    }

    public static void estilizarCampos(JTextComponent... campos) {
        for (JTextComponent campo : campos) {
            campo.setBackground(CARD);
            campo.setForeground(TEXTO);
            campo.putClientProperty(FlatClientProperties.STYLE, "arc: 10");
            if (campo instanceof JPasswordField) {
                campo.putClientProperty(FlatClientProperties.STYLE, "arc: 10; showRevealButton: true");
            }
        }
    }

    public static void placeholder(JTextComponent campo, String texto) {
        campo.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, texto);
    }

    /** Agrupa rótulo acima do campo para alinhamento vertical limpo em grade. */
    public static JPanel campoComRotulo(String texto, int mnemonic, JComponent campo) {
        JPanel box = new JPanel(new BorderLayout(0, 4));
        box.setOpaque(false);
        JLabel l = new JLabel(texto);
        l.setFont(escolherFonte(Font.BOLD, 12));
        l.setForeground(TEXTO);
        l.setLabelFor(campo);
        if (mnemonic != 0) {
            l.setDisplayedMnemonic(mnemonic);
        }
        box.add(l, BorderLayout.NORTH);
        box.add(campo, BorderLayout.CENTER);
        return box;
    }

    /** JScrollPane sem borda para evitar cortes em janelas menores. */
    public static JScrollPane scrollLimpo(Component view) {
        JScrollPane sp = new JScrollPane(view);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    /** Ícone do sistema (cruz branca sobre círculo verde-petróleo com aro verde-limão). */
    public static BufferedImage icone(int tamanho) {
        BufferedImage img = new BufferedImage(tamanho, tamanho, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(LIMA);
        g.fillOval(0, 0, tamanho, tamanho);
        int margem = Math.max(2, tamanho / 12);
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
