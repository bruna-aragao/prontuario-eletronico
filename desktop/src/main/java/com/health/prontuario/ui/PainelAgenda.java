package com.health.prontuario.ui;

import com.health.prontuario.client.AgendamentoDto;
import com.health.prontuario.client.ApiClient;
import com.health.prontuario.client.PacienteDto;
import com.health.prontuario.util.Validacao;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.ListDataEvent;
import javax.swing.event.ListDataListener;
import javax.swing.table.DefaultTableModel;

/**
 * Agenda de consultas e exames (recepção e médico): mostra o que está agendado,
 * permite marcar e cancelar. Não mostra nenhum dado clínico.
 */
public class PainelAgenda extends JPanel {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private record Tipo(String codigo, String rotulo) {
        @Override public String toString() { return rotulo; }
    }

    private final ApiClient api;
    private final ModeloPacientes modelo;
    private final JTable tabela = Tabelas.somenteLeitura("Paciente", "Tipo", "Especialidade / exame", "Data e hora");
    private final List<AgendamentoDto> exibidos = new ArrayList<>();
    private final JComboBox<Tipo> tipo = new JComboBox<>(new Tipo[] {
        new Tipo("CONSULTA", "Consulta"), new Tipo("EXAME", "Exame")});
    private final JTextField descricao = new JTextField(24);
    private final JTextField data = new JTextField(10);
    private final JTextField hora = new JTextField(5);
    private final JButton agendar = new BotaoPrimario("Agendar");
    private final JButton cancelar = new JButton("Cancelar agendamento selecionado");
    private final JCheckBox soSelecionado = new JCheckBox("Mostrar só o paciente selecionado");
    private final JLabel status = new JLabel(" ");
    private int sequencia = 0;

    public PainelAgenda(ApiClient api, ModeloPacientes modelo) {
        super(new BorderLayout(8, 8));
        this.api = api;
        this.modelo = modelo;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        tabela.getAccessibleContext().setAccessibleName("Consultas e exames agendados");
        tipo.setPrototypeDisplayValue(new Tipo("", "Consulta    "));

        JPanel topo = new JPanel(new BorderLayout());
        topo.add(new SeletorPaciente(api, modelo), BorderLayout.WEST);
        soSelecionado.setMnemonic(KeyEvent.VK_S);
        soSelecionado.addActionListener(e -> carregar());
        topo.add(soSelecionado, BorderLayout.EAST);
        add(topo, BorderLayout.NORTH);

        JPanel centro = new JPanel(new BorderLayout(4, 4));
        centro.add(new JScrollPane(tabela), BorderLayout.CENTER);
        JPanel rodape = new JPanel(new BorderLayout());
        rodape.add(status, BorderLayout.CENTER);
        cancelar.setMnemonic(KeyEvent.VK_C);
        cancelar.addActionListener(e -> cancelarSelecionado());
        JButton atualizar = new JButton("Atualizar agenda");
        atualizar.setMnemonic(KeyEvent.VK_A);
        atualizar.addActionListener(e -> carregar());
        JPanel botoes = new JPanel();
        botoes.add(cancelar);
        botoes.add(atualizar);
        rodape.add(botoes, BorderLayout.EAST);
        centro.add(rodape, BorderLayout.SOUTH);
        add(centro, BorderLayout.CENTER);
        add(criarFormulario(), BorderLayout.SOUTH);

        modelo.addListDataListener(new ListDataListener() {
            @Override public void contentsChanged(ListDataEvent e) {
                if (soSelecionado.isSelected()) {
                    SwingUtilities.invokeLater(PainelAgenda.this::carregar);
                }
            }
            @Override public void intervalAdded(ListDataEvent e) { }
            @Override public void intervalRemoved(ListDataEvent e) { }
        });
    }

    @Override
    public void addNotify() {
        super.addNotify();
        carregar();
    }

    private JPanel criarFormulario() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createTitledBorder("Novo agendamento para o paciente selecionado"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 6, 3, 6);
        c.anchor = GridBagConstraints.WEST;

        JLabel rTipo = rotulo("Tipo", KeyEvent.VK_T, tipo);
        JLabel rDesc = rotulo("Especialidade ou nome do exame *", KeyEvent.VK_E, descricao);
        JLabel rData = rotulo("Data * (dd/mm/aaaa)", KeyEvent.VK_D, data);
        JLabel rHora = rotulo("Hora * (hh:mm)", KeyEvent.VK_H, hora);
        c.gridx = 0; c.gridy = 0; p.add(rTipo, c);
        c.gridx = 1; p.add(tipo, c);
        c.gridx = 2; p.add(rDesc, c);
        c.gridx = 3; p.add(descricao, c);
        c.gridx = 0; c.gridy = 1; p.add(rData, c);
        c.gridx = 1; p.add(data, c);
        c.gridx = 2; p.add(rHora, c);
        c.gridx = 3; p.add(hora, c);
        agendar.setMnemonic(KeyEvent.VK_G);
        agendar.addActionListener(e -> agendar());
        c.gridx = 3; c.gridy = 2; p.add(agendar, c);
        return p;
    }

    private static JLabel rotulo(String texto, int tecla, java.awt.Component campo) {
        JLabel l = new JLabel(texto);
        l.setLabelFor(campo);
        l.setDisplayedMnemonic(tecla);
        return l;
    }

    private void agendar() {
        PacienteDto paciente = modelo.selecionado();
        if (paciente == null) {
            Mensagens.erro(this, "Selecione um paciente antes de agendar.");
            return;
        }
        Tipo t = (Tipo) tipo.getSelectedItem();
        String desc;
        LocalDateTime quando;
        try {
            desc = Validacao.obrigatorio("Especialidade ou nome do exame", descricao.getText());
            if (desc.length() > 100) {
                throw new IllegalArgumentException("A especialidade ou o nome do exame deve ter no máximo 100 caracteres.");
            }
            quando = Validacao.dataHoraFutura(data.getText(), hora.getText(), LocalDateTime.now());
        } catch (IllegalArgumentException e) {
            Mensagens.erro(this, e.getMessage());
            return;
        }
        status.setText("Agendando...");
        Tarefas.executar(() -> api.criarAgendamento(paciente.id(), t.codigo(), desc, quando), a -> {
            descricao.setText("");
            data.setText("");
            hora.setText("");
            status.setText(t.rotulo() + " de " + paciente.nome() + " agendada para " + FORMATO.format(a.dataHora()) + ".");
            carregar();
        }, e -> {
            status.setText(" ");
            Mensagens.erro(this, e.getMessage());
        }, agendar);
    }

    private void cancelarSelecionado() {
        int linha = tabela.getSelectedRow();
        if (linha < 0) {
            Mensagens.erro(this, "Selecione na tabela o agendamento que deseja cancelar.");
            return;
        }
        AgendamentoDto a = exibidos.get(tabela.convertRowIndexToModel(linha));
        int r = JOptionPane.showConfirmDialog(this,
                "Cancelar " + a.tipo().toLowerCase() + " de " + a.pacienteNome() + " em "
                        + FORMATO.format(a.dataHora()) + "?",
                "Cancelar agendamento", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (r != JOptionPane.YES_OPTION) {
            return;
        }
        Tarefas.executar(() -> { api.cancelarAgendamento(a.id()); return Boolean.TRUE; }, ok -> {
            status.setText("Agendamento cancelado.");
            carregar();
        }, e -> Mensagens.erro(this, e.getMessage()), cancelar);
    }

    /** Recarrega a lista de agendamentos futuros (de todos ou só do paciente selecionado). */
    void carregar() {
        Long id = null;
        if (soSelecionado.isSelected()) {
            PacienteDto p = modelo.selecionado();
            if (p == null) {
                exibir(List.of());
                status.setText("Selecione um paciente.");
                return;
            }
            id = p.id();
        }
        int minha = ++sequencia;
        Long idFinal = id;
        Tarefas.executar(() -> api.listarAgendamentos(idFinal), lista -> {
            if (minha == sequencia) {
                exibir(lista);
            }
        }, e -> {
            if (minha == sequencia) {
                status.setText("Falha ao carregar a agenda: " + e.getMessage());
            }
        });
    }

    private void exibir(List<AgendamentoDto> lista) {
        DefaultTableModel m = Tabelas.modelo(tabela);
        m.setRowCount(0);
        exibidos.clear();
        exibidos.addAll(lista);
        for (AgendamentoDto a : lista) {
            m.addRow(new Object[] {a.pacienteNome(), "CONSULTA".equals(a.tipo()) ? "Consulta" : "Exame",
                a.descricao(), FORMATO.format(a.dataHora())});
        }
        status.setText(lista.isEmpty() ? "Nenhuma consulta ou exame agendado." : lista.size() + " agendamento(s).");
    }
}
