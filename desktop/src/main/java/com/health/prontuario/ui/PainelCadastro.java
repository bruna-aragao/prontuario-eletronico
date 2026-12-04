package com.health.prontuario.ui;

import com.health.prontuario.client.ApiClient;
import com.health.prontuario.client.ApiException;
import com.health.prontuario.client.PacienteDto;
import com.health.prontuario.files.ImportadorPacientes;
import com.health.prontuario.files.Linha;
import com.health.prontuario.files.LinhaRejeitada;
import com.health.prontuario.files.PacienteCsv;
import com.health.prontuario.files.ResultadoLeitura;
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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JSeparator;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/** Triagem inicial (recepção): grade organizada com seções separadas para cadastro e ações em lote. */
public class PainelCadastro extends JPanel {

    private final ApiClient api;
    private final ModeloPacientes modelo;
    private final JTextField nome = new JTextField(30);
    private final JTextField nascimento = new JTextField(12);
    private final JTextField usuario = new JTextField(16);
    private final JPasswordField senhaAcesso = new JPasswordField(16);
    private final JButton cadastrar = new BotaoPrimario("Cadastrar paciente");
    private final JButton criarAcesso = new BotaoSecundario("Criar acesso para já cadastrado...");
    private final JButton importar = new BotaoSecundario("Importar pacientes (CSV)");
    private final JLabel status = new JLabel(" ");

    public PainelCadastro(ApiClient api, ModeloPacientes modelo) {
        super(new BorderLayout());
        this.api = api;
        this.modelo = modelo;
        setBackground(Tema.FUNDO);
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        Tema.estilizarCampos(nome, nascimento, usuario, senhaAcesso);
        Tema.placeholder(nome, "Nome completo do paciente");
        Tema.placeholder(nascimento, "dd/mm/aaaa");
        Tema.placeholder(usuario, "Opcional (3 a 30 caracteres)");
        Tema.placeholder(senhaAcesso, "6 a 72 caracteres (se informar login)");

        JPanel container = new JPanel();
        container.setOpaque(false);
        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));

        // Barra superior separada para ações utilitárias / lote
        JPanel barraUtil = new PainelCard(new BorderLayout(10, 0), 12, 18);
        barraUtil.setAlignmentX(LEFT_ALIGNMENT);
        JLabel titUtil = new JLabel("<html><b>Recepção & Triagem</b><br>"
                + "<span style='color:#52606D;font-size:11px;'>Cadastre novos pacientes individualmente ou importe em lote via CSV.</span></html>");
        titUtil.setFont(Tema.escolherFonte(Font.PLAIN, 13));
        barraUtil.add(titUtil, BorderLayout.CENTER);

        criarAcesso.setMnemonic(KeyEvent.VK_A);
        criarAcesso.addActionListener(e -> criarAcessoParaExistente());
        importar.setMnemonic(KeyEvent.VK_I);
        importar.setToolTipText("Colunas: " + ImportadorPacientes.CABECALHO);
        importar.addActionListener(e -> {
            File f = Arquivos.escolherParaAbrir(this, "Importar pacientes (CSV)");
            if (f != null) {
                importar(f);
            }
        });
        JPanel acoesUtil = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acoesUtil.setOpaque(false);
        acoesUtil.add(criarAcesso);
        acoesUtil.add(importar);
        barraUtil.add(acoesUtil, BorderLayout.EAST);
        container.add(barraUtil);
        container.add(Box.createVerticalStrut(12));

        // Card do formulário organizado em 2 seções com rótulos acima dos campos
        JPanel card = new PainelCard(new GridBagLayout(), 20, 24);
        card.setAlignmentX(LEFT_ALIGNMENT);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 6, 5, 6);
        c.anchor = GridBagConstraints.NORTHWEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        JLabel secao1 = new JLabel("1. Dados do Paciente (Obrigatórios)");
        secao1.setFont(Tema.escolherFonte(Font.BOLD, 15));
        secao1.setForeground(Tema.PRIMARIA_ESCURA);
        c.gridx = 0; c.gridy = 0; c.gridwidth = 2; c.weightx = 1.0;
        card.add(secao1, c);

        c.gridwidth = 1;
        c.gridy = 1;
        c.gridx = 0; c.weightx = 0.65;
        card.add(Tema.campoComRotulo("Nome completo *", KeyEvent.VK_N, nome), c);
        c.gridx = 1; c.weightx = 0.35;
        card.add(Tema.campoComRotulo("Data de nascimento * (dd/mm/aaaa)", KeyEvent.VK_D, nascimento), c);

        c.gridx = 0; c.gridy = 2; c.gridwidth = 2; c.weightx = 1.0; c.insets = new Insets(10, 6, 6, 6);
        card.add(new JSeparator(), c);

        c.gridy = 3; c.insets = new Insets(2, 6, 4, 6);
        JLabel secao2 = new JLabel("<html><b>2. Acesso ao Portal do Paciente (Opcional)</b>  "
                + "<span style='color:#52606D;font-size:11px;'>— Preencha apenas se o paciente já for acessar o sistema</span></html>");
        secao2.setFont(Tema.escolherFonte(Font.PLAIN, 14));
        secao2.setForeground(Tema.PRIMARIA_ESCURA);
        card.add(secao2, c);

        usuario.setToolTipText("Login que o paciente usará para ver o próprio histórico");
        senhaAcesso.setToolTipText("De 6 a 72 caracteres. Sem login, deixe em branco");
        c.gridwidth = 1; c.gridy = 4; c.insets = new Insets(5, 6, 5, 6);
        c.gridx = 0; c.weightx = 0.5;
        card.add(Tema.campoComRotulo("Login do paciente", KeyEvent.VK_L, usuario), c);
        c.gridx = 1; c.weightx = 0.5;
        card.add(Tema.campoComRotulo("Senha inicial", KeyEvent.VK_H, senhaAcesso), c);

        cadastrar.setMnemonic(KeyEvent.VK_C);
        cadastrar.addActionListener(e -> cadastrar());
        JPanel barraEnvio = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        barraEnvio.setOpaque(false);
        barraEnvio.add(cadastrar);
        c.gridx = 0; c.gridy = 5; c.gridwidth = 2; c.weightx = 1.0; c.insets = new Insets(14, 6, 4, 6);
        card.add(barraEnvio, c);

        status.setFont(Tema.escolherFonte(Font.BOLD, 13));
        status.setForeground(Tema.PRIMARIA_ESCURA);
        c.gridy = 6; c.insets = new Insets(6, 6, 0, 6);
        card.add(status, c);

        container.add(card);
        add(Tema.scrollLimpo(container), BorderLayout.CENTER);
    }

    private void cadastrar() {
        String n;
        LocalDate data;
        try {
            n = Validacao.obrigatorio("Nome completo", nome.getText());
            data = Validacao.dataNascimento(nascimento.getText(), LocalDate.now());
        } catch (IllegalArgumentException e) {
            Mensagens.erro(this, e.getMessage());
            return;
        }
        String loginDigitado = usuario.getText();
        String senhaDigitada = new String(senhaAcesso.getPassword());
        final String login;
        final String senha;
        try {
            if (loginDigitado.isBlank() && senhaDigitada.isEmpty()) {
                login = null;
                senha = null;
            } else {
                login = Validacao.login(loginDigitado);
                senha = Validacao.senhaNova(senhaDigitada, senhaDigitada);
            }
        } catch (IllegalArgumentException e) {
            Mensagens.erro(this, e.getMessage());
            return;
        }
        status.setText("Cadastrando...");
        Tarefas.executar(() -> {
            PacienteDto criado = api.criarPaciente(n, data, login);
            String aviso = null;
            if (login != null) {
                try {
                    api.criarAcessoPaciente(login, senha, criado.id());
                } catch (ApiException e) {
                    aviso = "O paciente foi cadastrado, mas o acesso não foi criado: " + e.getMessage()
                            + "\nUse \"Criar acesso para já cadastrado\" para tentar de novo.";
                }
            }
            return new Object[] {criado, aviso};
        }, r -> {
            PacienteDto p = (PacienteDto) r[0];
            status.setText("<html>Paciente <b>" + p.nome() + "</b> cadastrado com o nº " + p.id()
                    + (login != null && r[1] == null ? " (acesso criado)" : "")
                    + ". Já disponível na agenda e no prontuário.</html>");
            if (r[1] != null) {
                Mensagens.erro(this, (String) r[1]);
            }
            nome.setText("");
            nascimento.setText("");
            usuario.setText("");
            senhaAcesso.setText("");
            nome.requestFocusInWindow();
            Tarefas.executar(api::listarPacientes, lista -> {
                modelo.definir(lista);
                modelo.selecionarPorId(p.id());
            }, e -> Mensagens.erro(this, e.getMessage()));
        }, e -> {
            status.setText(" ");
            Mensagens.erro(this, e.getMessage());
        }, cadastrar);
    }

    /** Dá acesso (login e senha) a um paciente já cadastrado em um diálogo estilizado. */
    private void criarAcessoParaExistente() {
        if (modelo.getSize() == 0) {
            Mensagens.erro(this, "Não há pacientes cadastrados. Cadastre o paciente primeiro.");
            return;
        }
        JDialog d = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Criar acesso do paciente", JDialog.ModalityType.APPLICATION_MODAL);
        JComboBox<PacienteDto> escolha = new JComboBox<>(modelo);
        JTextField login = new JTextField(18);
        JPasswordField senha = new JPasswordField(18);
        JPasswordField repete = new JPasswordField(18);
        Tema.estilizarCampos(login, senha, repete);
        Tema.placeholder(login, "3 a 30 caracteres");
        Tema.placeholder(senha, "Mínimo 6 caracteres");
        Tema.placeholder(repete, "Repita a senha");

        JPanel card = new PainelCard(new GridBagLayout(), 18, 22);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 6, 5, 6);
        g.anchor = GridBagConstraints.NORTHWEST;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1.0;

        g.gridx = 0; g.gridy = 0; card.add(Tema.campoComRotulo("Paciente", 0, escolha), g);
        g.gridy = 1; card.add(Tema.campoComRotulo("Login de acesso", 0, login), g);
        g.gridy = 2; card.add(Tema.campoComRotulo("Senha (6 a 72 caracteres)", 0, senha), g);
        g.gridy = 3; card.add(Tema.campoComRotulo("Repita a senha", 0, repete), g);

        JButton okBtn = new BotaoPrimario("Criar acesso");
        JButton cancelBtn = new BotaoSecundario("Cancelar");
        cancelBtn.addActionListener(e -> d.dispose());
        okBtn.addActionListener(e -> {
            PacienteDto p = (PacienteDto) escolha.getSelectedItem();
            if (p == null) {
                return;
            }
            String l;
            String s;
            try {
                l = Validacao.login(login.getText());
                s = Validacao.senhaNova(new String(senha.getPassword()), new String(repete.getPassword()));
            } catch (IllegalArgumentException ex) {
                Mensagens.erro(d, ex.getMessage());
                return;
            }
            status.setText("Criando acesso...");
            Tarefas.executar(() -> { api.criarAcessoPaciente(l, s, p.id()); return Boolean.TRUE; },
                    ok -> {
                        d.dispose();
                        status.setText("<html>Acesso <b>\"" + l + "\"</b> criado para " + p.nome() + ".</html>");
                    },
                    ex -> { status.setText(" "); Mensagens.erro(d, ex.getMessage()); }, okBtn);
        });

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.setOpaque(false);
        botoes.add(cancelBtn);
        botoes.add(okBtn);
        g.gridy = 4; g.insets = new Insets(12, 6, 2, 6);
        card.add(botoes, g);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(Tema.FUNDO);
        wrap.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        wrap.add(card, BorderLayout.CENTER);
        d.setContentPane(wrap);
        d.getRootPane().setDefaultButton(okBtn);
        d.pack();
        d.setMinimumSize(new Dimension(420, 360));
        d.setLocationRelativeTo(this);
        d.setVisible(true);
    }

    /** Importa pacientes de um CSV (em segundo plano) e mostra o resumo com as linhas rejeitadas. */
    public void importar(File arquivo) {
        status.setText("Importando " + arquivo.getName() + "...");
        Tarefas.executar(() -> {
            ResultadoLeitura<PacienteCsv> lido = ImportadorPacientes.ler(arquivo, LocalDate.now());
            List<LinhaRejeitada> rejeitadas = new ArrayList<>(lido.rejeitadas());
            int cadastrados = 0;
            for (Linha<PacienteCsv> l : lido.validas()) {
                try {
                    api.criarPaciente(l.valor().nome(), l.valor().nascimento(), l.valor().usuario());
                    cadastrados++;
                } catch (ApiException e) {
                    if (e.getStatus() == 0) {
                        throw new ApiException(0, "Importação interrompida após " + cadastrados
                                + " cadastro(s). " + e.getMessage());
                    }
                    rejeitadas.add(new LinhaRejeitada(l.numero(), l.conteudo(), e.getMessage().replace('\n', ' ')));
                }
            }
            rejeitadas.sort(java.util.Comparator.comparingInt(LinhaRejeitada::numero));
            return new Object[] {cadastrados, lido.totalLido(), rejeitadas};
        }, r -> {
            int cadastrados = (Integer) r[0];
            @SuppressWarnings("unchecked")
            List<LinhaRejeitada> rejeitadas = (List<LinhaRejeitada>) r[2];
            String resumo = "Arquivo: " + arquivo.getName() + "\n" + r[1] + " linha(s) de dados lida(s): "
                    + cadastrados + " cadastrada(s), " + rejeitadas.size() + " rejeitada(s).";
            status.setText("<html>" + resumo.substring(resumo.indexOf('\n') + 1) + "</html>");
            Tarefas.executar(api::listarPacientes, modelo::definir, e -> Mensagens.erro(this, e.getMessage()));
            Arquivos.mostrarResumo(this, "Importação de pacientes", resumo, rejeitadas);
        }, e -> {
            status.setText(" ");
            Mensagens.erro(this, e.getMessage());
        }, importar, cadastrar);
    }
}
