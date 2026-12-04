package com.health.prontuario.ui;

import com.health.prontuario.client.ApiClient;
import com.health.prontuario.client.SinalDto;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/** Portal do Paciente (somente leitura): exibe o histórico de sinais vitais e IMC com larguras proporcionais. */
public class PainelMeusSinais extends JPanel {

    private final ApiClient api;
    private final long pacienteId;
    private final JTable tabela = Tabelas.somenteLeitura(
            "Data e hora", "FC (bpm)", "SpO₂ (%)", "Temp (°C)", "Pressão (mmHg)", "Peso (kg)", "Altura (cm)", "IMC", "Responsável");
    private final JButton atualizar = new BotaoSecundario("Atualizar medições");
    private final JLabel status = new JLabel(" ");

    public PainelMeusSinais(ApiClient api, long pacienteId) {
        super(new BorderLayout(10, 10));
        this.api = api;
        this.pacienteId = pacienteId;
        setBackground(Tema.FUNDO);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        configurarColunas();

        JPanel topo = new PainelCard(new BorderLayout(10, 0), 12, 16);
        JLabel tit = new JLabel("Meus Sinais Vitais & Antropometria");
        tit.setFont(Tema.escolherFonte(Font.BOLD, 16));
        tit.setForeground(Tema.PRIMARIA_ESCURA);
        topo.add(tit, BorderLayout.WEST);

        JPanel dir = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        dir.setOpaque(false);
        atualizar.addActionListener(e -> carregar());
        dir.add(atualizar);
        topo.add(dir, BorderLayout.EAST);
        add(topo, BorderLayout.NORTH);

        JPanel centro = new PainelCard(new BorderLayout(8, 8), 12, 14);
        JScrollPane scroll = new JScrollPane(tabela);
        scroll.setBorder(BorderFactory.createLineBorder(Tema.BORDA));
        centro.add(scroll, BorderLayout.CENTER);
        status.setFont(Tema.escolherFonte(Font.PLAIN, 12));
        status.setForeground(Tema.TEXTO_SUAVE);
        centro.add(status, BorderLayout.SOUTH);
        add(centro, BorderLayout.CENTER);
    }

    private void configurarColunas() {
        int[] larguras = {145, 75, 75, 78, 115, 75, 80, 68, 130};
        DefaultTableCellRenderer centro = new DefaultTableCellRenderer();
        centro.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i = 0; i < larguras.length; i++) {
            tabela.getColumnModel().getColumn(i).setPreferredWidth(larguras[i]);
            if (i >= 1 && i <= 7) {
                tabela.getColumnModel().getColumn(i).setCellRenderer(centro);
            }
        }
    }

    @Override
    public void addNotify() {
        super.addNotify();
        carregar();
    }

    private void carregar() {
        status.setText("Carregando sinais vitais...");
        Tarefas.executar(() -> api.listarSinais(pacienteId), this::exibir,
                e -> status.setText("Não foi possível carregar os sinais vitais: " + e.getMessage()), atualizar);
    }

    private void exibir(List<SinalDto> lista) {
        DefaultTableModel m = Tabelas.modelo(tabela);
        m.setRowCount(0);
        for (SinalDto s : lista) {
            String pa = (s.pressaoSistolica() != null && s.pressaoDiastolica() != null)
                    ? s.pressaoSistolica() + "/" + s.pressaoDiastolica()
                    : (s.pressaoSistolica() != null ? s.pressaoSistolica() + "/-" : "");
            m.addRow(new Object[] {
                    Formatos.dataHora(s.medidoEm()),
                    nulo(s.frequenciaCardiaca()),
                    nulo(s.saturacaoO2()),
                    nulo(s.temperaturaC()),
                    pa,
                    nulo(s.pesoKg()),
                    nulo(s.alturaCm()),
                    nulo(s.imc()),
                    Formatos.vazioSeNulo(s.registradoPor())
            });
        }
        status.setText(lista.isEmpty() ? "Nenhuma medição registrada ainda." : lista.size() + " medição(ões) encontrada(s).");
    }

    private static String nulo(Object v) {
        return v == null ? "" : String.valueOf(v);
    }
}
