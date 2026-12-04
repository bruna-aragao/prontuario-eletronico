package com.health.prontuario.ui;

import com.health.prontuario.files.LinhaRejeitada;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.io.File;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;

/** Janelas de escolha de arquivo e de resumo de importação. */
public final class Arquivos {

    private Arquivos() { }

    /** Escolhe um .csv existente; devolve null se o usuário cancelar. */
    public static File escolherParaAbrir(Component pai, String titulo) {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle(titulo);
        fc.setFileFilter(new FileNameExtensionFilter("Arquivos CSV (*.csv)", "csv"));
        return fc.showOpenDialog(pai) == JFileChooser.APPROVE_OPTION ? fc.getSelectedFile() : null;
    }

    /** Escolhe o PDF, PNG ou JPG de um exame; devolve null se o usuário cancelar. */
    public static File escolherAnexo(Component pai) {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Arquivo do exame");
        fc.setFileFilter(new FileNameExtensionFilter("PDF, PNG ou JPG", "pdf", "png", "jpg", "jpeg"));
        return fc.showOpenDialog(pai) == JFileChooser.APPROVE_OPTION ? fc.getSelectedFile() : null;
    }

    /** Escolhe onde guardar o arquivo baixado de um exame (confirma antes de sobrescrever). */
    public static File escolherDestinoAnexo(Component pai, String nomeSugerido) {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Salvar arquivo do exame");
        fc.setSelectedFile(new File(nomeSugerido));
        if (fc.showSaveDialog(pai) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File f = fc.getSelectedFile();
        if (f.exists() && JOptionPane.showConfirmDialog(pai,
                "O arquivo " + f.getName() + " já existe. Deseja substituí-lo?",
                "Substituir arquivo", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE)
                != JOptionPane.YES_OPTION) {
            return null;
        }
        return f;
    }

    /** Escolhe onde salvar um .csv (acrescenta a extensão e confirma antes de sobrescrever). */
    public static File escolherParaSalvar(Component pai, String titulo, String nomeSugerido) {
        return escolherComExtensao(pai, titulo, nomeSugerido, "Arquivos CSV (*.csv)", "csv");
    }

    /** Escolhe onde salvar um .pdf (acrescenta a extensão e confirma antes de sobrescrever). */
    public static File escolherParaSalvarPdf(Component pai, String titulo, String nomeSugerido) {
        return escolherComExtensao(pai, titulo, nomeSugerido, "Documentos PDF (*.pdf)", "pdf");
    }

    private static File escolherComExtensao(Component pai, String titulo, String nomeSugerido,
                                            String descricao, String ext) {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle(titulo);
        fc.setFileFilter(new FileNameExtensionFilter(descricao, ext));
        fc.setSelectedFile(new File(nomeSugerido));
        if (fc.showSaveDialog(pai) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File f = fc.getSelectedFile();
        if (!f.getName().toLowerCase().endsWith("." + ext)) {
            f = new File(f.getParentFile(), f.getName() + "." + ext);
        }
        if (f.exists() && JOptionPane.showConfirmDialog(pai,
                "O arquivo " + f.getName() + " já existe. Deseja substituí-lo?",
                "Substituir arquivo", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE)
                != JOptionPane.YES_OPTION) {
            return null;
        }
        return f;
    }

    /** Resumo de uma importação: contagens e, se houver, a lista de linhas rejeitadas com o motivo. */
    public static void mostrarResumo(Component pai, String titulo, String resumo, List<LinhaRejeitada> rejeitadas) {
        StringBuilder sb = new StringBuilder(resumo);
        if (!rejeitadas.isEmpty()) {
            sb.append("\n\nLinhas não importadas:\n");
            for (LinhaRejeitada r : rejeitadas) {
                sb.append("• linha ").append(r.numero()).append(": ").append(r.motivo())
                  .append("\n    ").append(r.conteudo()).append('\n');
            }
        }
        JTextArea area = new JTextArea(sb.toString(), 12, 60);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setCaretPosition(0);
        area.getAccessibleContext().setAccessibleName("Resumo da importação");

        JDialog dialogo = new JDialog(SwingUtilities.getWindowAncestor(pai), titulo,
                java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        JPanel conteudo = new JPanel(new BorderLayout(8, 8));
        conteudo.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        conteudo.add(new JLabel(rejeitadas.isEmpty() ? "Importação concluída." : "Importação concluída com avisos."),
                BorderLayout.NORTH);
        conteudo.add(new JScrollPane(area), BorderLayout.CENTER);
        JButton fechar = new BotaoPrimario("Fechar");
        fechar.addActionListener(e -> dialogo.dispose());
        JPanel rodape = new JPanel();
        rodape.add(fechar);
        conteudo.add(rodape, BorderLayout.SOUTH);
        dialogo.setContentPane(conteudo);
        dialogo.getRootPane().setDefaultButton(fechar);
        dialogo.pack();
        dialogo.setMinimumSize(new Dimension(520, 300));
        dialogo.setLocationRelativeTo(pai);
        dialogo.setVisible(true);
    }
}
