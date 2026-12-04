package com.health.prontuario.ui;

import com.health.prontuario.client.SinalDto;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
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

    /** Tabela padronizada para histórico de sinais vitais e IMC (usada por médico e paciente). */
    public static JTable tabelaSinais() {
        JTable t = somenteLeitura(
                "Data e hora", "FC (bpm)", "SpO₂ (%)", "Temp (°C)",
                "Pressão (mmHg)", "Peso (kg)", "Altura (cm)", "IMC", "Responsável");
        int[] larguras = {145, 75, 75, 78, 115, 75, 80, 68, 130};
        DefaultTableCellRenderer centro = new DefaultTableCellRenderer();
        centro.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i = 0; i < larguras.length; i++) {
            t.getColumnModel().getColumn(i).setPreferredWidth(larguras[i]);
            if (i >= 1 && i <= 7) {
                t.getColumnModel().getColumn(i).setCellRenderer(centro);
            }
        }
        return t;
    }

    /** Preenche uma tabela criada por {@link #tabelaSinais()} com a lista recebida da API. */
    public static void preencherSinais(JTable tabela, List<SinalDto> lista) {
        DefaultTableModel m = modelo(tabela);
        m.setRowCount(0);
        for (SinalDto s : lista) {
            String pa = (s.pressaoSistolica() != null && s.pressaoDiastolica() != null)
                    ? s.pressaoSistolica() + "/" + s.pressaoDiastolica()
                    : (s.pressaoSistolica() != null ? s.pressaoSistolica() + "/-" : "");
            m.addRow(new Object[] {
                    Formatos.dataHora(s.medidoEm()),
                    textoNumero(s.frequenciaCardiaca()),
                    textoNumero(s.saturacaoO2()),
                    textoNumero(s.temperaturaC()),
                    pa,
                    textoNumero(s.pesoKg()),
                    textoNumero(s.alturaCm()),
                    textoNumero(s.imc()),
                    Formatos.vazioSeNulo(s.registradoPor())
            });
        }
    }

    private static String textoNumero(Object valor) {
        return valor == null ? "" : String.valueOf(valor);
    }
}
