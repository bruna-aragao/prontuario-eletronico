package com.health.prontuario.ui;

import com.health.prontuario.client.AgendamentoDto;
import com.health.prontuario.client.ApiClient;
import com.health.prontuario.client.PacienteDto;
import com.health.prontuario.files.ExportadorAgenda;
import com.health.prontuario.util.Validacao;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.ListDataEvent;
import javax.swing.event.ListDataListener;
import javax.swing.table.DefaultTableModel;

/**
 * Agenda de consultas e exames organizada com lembretes 24h, rodapé limpo e formulário compacto de 4 colunas.
 */
public class PainelAgenda extends JPanel {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private record Tipo(String codigo, String rotulo) {
        @Override public String toString() { return rotulo; }
    }

    private final ApiClient api;
    private final ModeloPacientes modelo;
    private final Long pacienteFixo;
    private final JTable tabela = Tabelas.somenteLeitura("Paciente", "Tipo", "Especialidade / exame", "Data e hora");
    private final List<AgendamentoDto> exibidos = new ArrayList<>();
    private final JComboBox<Tipo> tipo = new JComboBox<>(new Tipo[] {
        new Tipo("CONSULTA", "Consulta"), new Tipo("EXAME", "Exame")});
    private final JTextField descricao = new JTextField(20);
    private final JTextField data = new JTextField(10);
    private final JTextField hora = new JTextField(6);
    private final JButton agendar = new BotaoPrimario("Agendar");
    private final JButton concluir = new BotaoSecundario("Concluir selecionado");
    private final JButton cancelar = new BotaoSecundario("Cancelar selecionado");
    private final JButton exportar = new BotaoSecundario("Exportar CSV");
    private final JCheckBox soSelecionado = new JCheckBox("Só paciente selecionado");
    private final JLabel status = new JLabel(" ");
    private final JLabel lembretes = new JLabel("Nenhum compromisso nas próximas 24 horas.");
    private int sequencia = 0;

    /** Visão completa para Recepção e Médico. */
    public PainelAgenda(ApiClient api, ModeloPacientes modelo) {
        this(api, modelo, null);
    }

    /** Visão completa para o Portal do Paciente (ver, agendar e cancelar os próprios). */
    public PainelAgenda(ApiClient api, long pacienteFixo) {
        this(api, null, pacienteFixo);
    }

    private PainelAgenda(ApiClient api, ModeloPacientes modelo, Long pacienteFixo) {
        super(new BorderLayout(10, 10));
        this.api = api;
        this.modelo = modelo;
        this.pacienteFixo = pacienteFixo;
        boolean modoPaciente = (pacienteFixo != null);

        setBackground(Tema.FUNDO);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        Tema.estilizarCampos(descricao, data, hora);
        Tema.placeholder(descricao, "Ex.: Cardiologia ou Hemograma");
        Tema.placeholder(data, "dd/mm/aaaa");
        Tema.placeholder(hora, "hh:mm");
        tabela.getAccessibleContext().setAccessibleName("Consultas e exames agendados");
        tabela.getColumnModel().getColumn(0).setPreferredWidth(180);
        tabela.getColumnModel().getColumn(1).setPreferredWidth(95);
        tabela.getColumnModel().getColumn(2).setPreferredWidth(220);
        tabela.getColumnModel().getColumn(3).setPreferredWidth(140);

        JPanel topoGeral = new JPanel();
        topoGeral.setOpaque(false);
        topoGeral.setLayout(new BoxLayout(topoGeral, BoxLayout.Y_AXIS));

        JPanel topo = new PainelCard(new GridBagLayout(), 10, 16);
        topo.setAlignmentX(LEFT_ALIGNMENT);
        GridBagConstraints ct = new GridBagConstraints();
        ct.gridy = 0; ct.insets = new Insets(0, 0, 0, 10);
        if (!modoPaciente) {
            ct.gridx = 0; ct.weightx = 1.0; ct.fill = GridBagConstraints.HORIZONTAL;
            topo.add(new SeletorPaciente(api, modelo), ct);

            soSelecionado.setOpaque(false);
            soSelecionado.setFont(Tema.escolherFonte(Font.BOLD, 13));
            soSelecionado.setMnemonic(KeyEvent.VK_S);
            soSelecionado.addActionListener(e -> carregar());
            ct.gridx = 1; ct.weightx = 0; ct.fill = GridBagConstraints.NONE; ct.insets = new Insets(0, 0, 0, 0);
            topo.add(soSelecionado, ct);
        } else {
            JLabel titPac = new JLabel("Minhas Consultas e Exames — Agendamento e Acompanhamento");
            titPac.setFont(Tema.escolherFonte(Font.BOLD, 16));
            titPac.setForeground(Tema.PRIMARIA_ESCURA);
            ct.gridx = 0; ct.weightx = 1.0; ct.fill = GridBagConstraints.HORIZONTAL;
            topo.add(titPac, ct);
        }
        topoGeral.add(topo);
        topoGeral.add(Box.createVerticalStrut(8));

        JPanel cardLembrete = new PainelCard(new BorderLayout(12, 0), 10, 16, Tema.PRIMARIA_CLARA, Tema.PRIMARIA);
        cardLembrete.setAlignmentX(LEFT_ALIGNMENT);
        JLabel badgeLembrete = new JLabel("LEMBRETES (24H)");
        badgeLembrete.setFont(Tema.escolherFonte(Font.BOLD, 11));
        badgeLembrete.setForeground(Tema.PRIMARIA_ESCURA);
        badgeLembrete.setOpaque(true);
        badgeLembrete.setBackground(Tema.LIMA);
        badgeLembrete.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        lembretes.setFont(Tema.escolherFonte(Font.BOLD, 13));
        lembretes.setForeground(Tema.PRIMARIA_ESCURA);
        cardLembrete.add(badgeLembrete, BorderLayout.WEST);
        cardLembrete.add(lembretes, BorderLayout.CENTER);
        topoGeral.add(cardLembrete);

        add(topoGeral, BorderLayout.NORTH);

        JPanel centro = new PainelCard(new BorderLayout(8, 8), 12, 14);
        JScrollPane scroll = new JScrollPane(tabela);
        scroll.setBorder(BorderFactory.createLineBorder(Tema.BORDA));
        scroll.setMinimumSize(new Dimension(0, 170));
        centro.add(scroll, BorderLayout.CENTER);

        JPanel rodape = new JPanel(new BorderLayout(8, 6));
        rodape.setOpaque(false);
        status.setFont(Tema.escolherFonte(Font.PLAIN, 12));
        status.setForeground(Tema.TEXTO_SUAVE);
        rodape.add(status, BorderLayout.NORTH);

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.setOpaque(false);
        exportar.addActionListener(e -> exportarCsv());
        botoes.add(exportar);

        if (!modoPaciente) {
            concluir.setMnemonic(KeyEvent.VK_O);
            concluir.addActionListener(e -> confirmarAcao(true));
            botoes.add(concluir);
        } else {
            cancelar.setText("Cancelar meu agendamento");
        }
        cancelar.setMnemonic(KeyEvent.VK_C);
        cancelar.addActionListener(e -> confirmarAcao(false));
        botoes.add(cancelar);

        JButton atualizar = new BotaoSecundario("Atualizar");
        atualizar.setMnemonic(KeyEvent.VK_A);
        atualizar.addActionListener(e -> carregar());
        botoes.add(atualizar);

        rodape.add(botoes, BorderLayout.SOUTH);
        centro.add(rodape, BorderLayout.SOUTH);

        JScrollPane formScroll = Tema.scrollLimpo(criarFormulario(modoPaciente));
        formScroll.setMinimumSize(new Dimension(0, 145));
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, centro, formScroll);
        split.setResizeWeight(0.65);
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setOpaque(false);
        split.setDividerSize(8);
        add(split, BorderLayout.CENTER);

        if (!modoPaciente) {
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
    }

    @Override
    public void addNotify() {
        super.addNotify();
        carregar();
    }

    private JPanel criarFormulario(boolean modoPaciente) {
        JPanel p = new PainelCard(new GridBagLayout(), 14, 18);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        c.anchor = GridBagConstraints.NORTHWEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        JLabel cab = new JLabel(modoPaciente
                ? "Agendar minha consulta ou exame"
                : "Novo agendamento para o paciente selecionado");
        cab.setFont(Tema.escolherFonte(Font.BOLD, 15));
        cab.setForeground(Tema.PRIMARIA_ESCURA);
        c.gridx = 0; c.gridy = 0; c.gridwidth = 4; c.weightx = 1.0;
        p.add(cab, c);

        c.gridwidth = 1; c.gridy = 1;
        c.gridx = 0; c.weightx = 0.20;
        p.add(Tema.campoComRotulo("Tipo", KeyEvent.VK_T, tipo), c);

        c.gridx = 1; c.weightx = 0.45;
        p.add(Tema.campoComRotulo("Especialidade ou exame *", KeyEvent.VK_E, descricao), c);

        c.gridx = 2; c.weightx = 0.20;
        p.add(Tema.campoComRotulo("Data * (dd/mm/aaaa)", KeyEvent.VK_D, data), c);

        c.gridx = 3; c.weightx = 0.15;
        p.add(Tema.campoComRotulo("Hora * (hh:mm)", KeyEvent.VK_H, hora), c);

        agendar.setMnemonic(KeyEvent.VK_G);
        agendar.addActionListener(e -> agendar());
        JPanel barraAgendar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        barraAgendar.setOpaque(false);
        barraAgendar.add(agendar);
        c.gridx = 0; c.gridy = 2; c.gridwidth = 4; c.weightx = 1.0; c.insets = new Insets(8, 6, 0, 6);
        p.add(barraAgendar, c);

        return p;
    }

    private void agendar() {
        final long idAlvo;
        final String nomeAlvo;
        if (pacienteFixo != null) {
            idAlvo = pacienteFixo;
            nomeAlvo = "você";
        } else {
            PacienteDto paciente = modelo.selecionado();
            if (paciente == null) {
                Mensagens.erro(this, "Selecione um paciente antes de agendar.");
                return;
            }
            idAlvo = paciente.id();
            nomeAlvo = paciente.nome();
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
        Tarefas.executar(() -> api.criarAgendamento(idAlvo, t.codigo(), desc, quando), a -> {
            descricao.setText("");
            data.setText("");
            hora.setText("");
            status.setText(t.rotulo() + " para " + nomeAlvo + " agendada para " + FORMATO.format(a.dataHora()) + ".");
            carregar();
        }, e -> {
            status.setText(" ");
            Mensagens.erro(this, e.getMessage());
        }, agendar);
    }

    private void confirmarAcao(boolean concluirAcao) {
        int linha = tabela.getSelectedRow();
        if (linha < 0) {
            Mensagens.erro(this, "Selecione na tabela o agendamento desejado.");
            return;
        }
        AgendamentoDto a = exibidos.get(tabela.convertRowIndexToModel(linha));
        String titulo = concluirAcao ? "Confirmar conclusão" : "Confirmar cancelamento";
        String pergunta = concluirAcao ? "Marcar como concluído?" : "Cancelar agendamento?";
        String btnTexto = concluirAcao ? "Confirmar conclusão" : "Confirmar cancelamento";
        JDialog d = new JDialog(SwingUtilities.getWindowAncestor(this),
                titulo, JDialog.ModalityType.APPLICATION_MODAL);
        JPanel card = new PainelCard(new BorderLayout(10, 12), 18, 22);
        JLabel txt = new JLabel("<html><b>" + pergunta + "</b><br><br>"
                + "Deseja " + (concluirAcao ? "concluir" : "cancelar") + " <b>" + a.tipo().toLowerCase()
                + "</b> (" + a.descricao() + ") de <b>"
                + a.pacienteNome() + "</b> em " + FORMATO.format(a.dataHora()) + "?</html>");
        txt.setFont(Tema.escolherFonte(Font.PLAIN, 13));
        txt.setForeground(Tema.TEXTO);
        card.add(txt, BorderLayout.CENTER);

        JButton btnNao = new BotaoSecundario("Voltar");
        JButton btnSim = new BotaoPrimario(btnTexto);
        btnNao.addActionListener(e -> d.dispose());
        btnSim.addActionListener(e -> Tarefas.executar(() -> {
            if (concluirAcao) {
                api.concluirAgendamento(a.id());
            } else {
                api.cancelarAgendamento(a.id());
            }
            return Boolean.TRUE;
        }, ok -> {
            d.dispose();
            status.setText(concluirAcao ? "Agendamento marcado como concluído." : "Agendamento cancelado.");
            carregar();
        }, ex -> {
            d.dispose();
            Mensagens.erro(this, ex.getMessage());
        }, btnSim));

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.setOpaque(false);
        botoes.add(btnNao);
        botoes.add(btnSim);
        card.add(botoes, BorderLayout.SOUTH);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(Tema.FUNDO);
        wrap.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        wrap.add(card, BorderLayout.CENTER);
        d.setContentPane(wrap);
        d.getRootPane().setDefaultButton(btnNao);
        d.pack();
        d.setMinimumSize(new Dimension(430, 190));
        d.setLocationRelativeTo(this);
        d.setVisible(true);
    }

    private void exportarCsv() {
        File destino = Arquivos.escolherParaSalvar(this, "Exportar agenda (CSV)", "agenda.csv");
        if (destino == null) {
            return;
        }
        List<AgendamentoDto> copia = new ArrayList<>(exibidos);
        Tarefas.executar(() -> ExportadorAgenda.exportar(copia, destino),
                n -> Mensagens.info(this, n + " agendamento(s) exportado(s) para " + destino.getName() + "."),
                e -> Mensagens.erro(this, e.getMessage()), exportar);
    }

    void carregar() {
        Long id = pacienteFixo;
        if (id == null && soSelecionado.isSelected()) {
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
        atualizarLembretes(lista);
        status.setText(lista.isEmpty() ? "Nenhuma consulta ou exame agendado." : lista.size() + " agendamento(s).");
    }

    private void atualizarLembretes(List<AgendamentoDto> lista) {
        LocalDateTime agora = LocalDateTime.now();
        LocalDateTime limite24h = agora.plusHours(24);
        List<AgendamentoDto> proximos = lista.stream()
                .filter(a -> !a.dataHora().isBefore(agora) && !a.dataHora().isAfter(limite24h))
                .sorted(Comparator.comparing(AgendamentoDto::dataHora))
                .toList();

        if (proximos.isEmpty()) {
            lembretes.setText("<html>Nenhum compromisso nas próximas 24 horas.</html>");
            return;
        }
        AgendamentoDto primeiro = proximos.get(0);
        String prefixo = proximos.size() == 1
                ? "1 compromisso nas próximas 24h: "
                : proximos.size() + " compromissos nas próximas 24h • Próximo: ";
        lembretes.setText("<html>" + prefixo + "<b>" + primeiro.pacienteNome() + "</b> — "
                + primeiro.descricao() + " (" + FORMATO.format(primeiro.dataHora()) + ")</html>");
    }
}
