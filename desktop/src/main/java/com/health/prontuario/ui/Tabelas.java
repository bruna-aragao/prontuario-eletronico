package com.health.prontuario.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

public final class Tabelas {

    private Tabelas() { }

    /** Tabela somente leitura, com cabeçalho verde-petróleo e ordenação ao clicar no cabeçalho. */
    public static JTable somenteLeitura(String... colunas) {
        DefaultTableModel modelo = new DefaultTableModel(colunas, 0) {
            @Override
            public boolean isCellEditable(int linha, int coluna) {
                return false;
            }
        };
        JTable tabela = new JTable(modelo);
        tabela.setAutoCreateRowSorter(true);
        tabela.setFillsViewportHeight(true);
        tabela.setBackground(Tema.CARD);
        tabela.setForeground(Tema.TEXTO);
        tabela.setSelectionBackground(Tema.PRIMARIA_CLARA);
        tabela.setSelectionForeground(Tema.PRIMARIA_ESCURA);
        tabela.setRowHeight(34);
        tabela.setIntercellSpacing(new Dimension(0, 1));
        tabela.setGridColor(Tema.BORDA);
        tabela.setShowHorizontalLines(true);
        tabela.setShowVerticalLines(false);

        JTableHeader header = tabela.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(0, 36));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                        table, value, isSelected, hasFocus, row, column);
                lbl.setBackground(Tema.PRIMARIA);
                lbl.setForeground(Color.WHITE);
                lbl.setFont(Tema.escolherFonte(Font.BOLD, 13));
                lbl.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 0, 1, Tema.PRIMARIA_ESCURA),
                        BorderFactory.createEmptyBorder(6, 10, 6, 10)));
                lbl.setOpaque(true);
                return lbl;
            }
        });
        return tabela;
    }

    public static DefaultTableModel modelo(JTable tabela) {
        return (DefaultTableModel) tabela.getModel();
    }
}
