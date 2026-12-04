package com.health.prontuario.ui;

import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

public final class Tabelas {

    private Tabelas() { }

    /** Tabela somente leitura, com ordenação ao clicar no cabeçalho. */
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
        tabela.getTableHeader().setReorderingAllowed(false);
        tabela.getTableHeader().setFont(Tema.escolherFonte(java.awt.Font.BOLD, 14));
        tabela.setRowHeight(30);
        tabela.setIntercellSpacing(new java.awt.Dimension(0, 1));
        tabela.setGridColor(Tema.BORDA);
        tabela.setShowHorizontalLines(true);
        tabela.setShowVerticalLines(false);
        return tabela;
    }

    public static DefaultTableModel modelo(JTable tabela) {
        return (DefaultTableModel) tabela.getModel();
    }
}
