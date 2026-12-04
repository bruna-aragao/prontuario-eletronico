package com.health.prontuario.ui;

import com.health.prontuario.client.ApiClient;
import com.health.prontuario.client.ApiException;
import com.health.prontuario.client.PacienteDto;
import com.health.prontuario.files.ImportadorPacientes;
import com.health.prontuario.files.Linha;
import com.health.prontuario.files.LinhaRejeitada;
import com.health.prontuario.files.PacienteCsv;
import com.health.prontuario.files.ResultadoLeitura;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import com.health.prontuario.util.Validacao;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import java.time.LocalDate;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/** Triagem inicial (recepção): coleta os dados do paciente e cria o cadastro. */
public class PainelCadastro extends JPanel {

    private final ApiClient api;
    private final ModeloPacientes modelo;
    private final JTextField nome = new JTextField(30);
    private final JTextField nascimento = new JTextField(10);
    private final JTextField usuario = new JTextField(16);
    private final JPasswordField senhaAcesso = new JPasswordField(16);
    private final JButton cadastrar = new BotaoPrimario("Cadastrar paciente");
    private final JButton criarAcesso = new JButton("Criar acesso de paciente já cadastrado...");
    private final JButton importar = new JButton("Importar pacientes (CSV)");
    private final JLabel status = new JLabel(" ");

    public PainelCadastro(ApiClient api, ModeloPacientes modelo) {
        super(new GridBagLayout());
        this.api = api;
        this.modelo = modelo;
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.WEST;

        JLabel titulo = new JLabel("Triagem inicial: dados do paciente");
        titulo.setFont(Tema.escolherFonte(java.awt.Font.BOLD, 18));
        titulo.setForeground(Tema.PRIMARIA_ESCURA);
        c.gridx = 0; c.gridy = 0; c.gridwidth = 2;
        add(titulo, c);
        c.gridwidth = 1;

        linha(c, 1, "Nome completo *", KeyEvent.VK_N, nome);
        linha(c, 2, "Data de nascimento * (dd/mm/aaaa)", KeyEvent.VK_D, nascimento);
        linha(c, 3, "Login do paciente (opcional)", KeyEvent.VK_L, usuario);
        usuario.setToolTipText("Login que o paciente usará para ver o próprio histórico");
        linha(c, 4, "Senha do paciente (com login)", KeyEvent.VK_H, senhaAcesso);
        senhaAcesso.setToolTipText("De 6 a 72 caracteres. Sem login, deixe em branco");

        cadastrar.setMnemonic(KeyEvent.VK_C);
        cadastrar.addActionListener(e -> cadastrar());
        c.gridx = 1; c.gridy = 5;
        add(cadastrar, c);

        criarAcesso.setMnemonic(KeyEvent.VK_A);
        criarAcesso.addActionListener(e -> criarAcessoParaExistente());
        c.gridy = 6;
        add(criarAcesso, c);

        importar.setMnemonic(KeyEvent.VK_I);
        importar.setToolTipText("Colunas: " + ImportadorPacientes.CABECALHO);
        importar.addActionListener(e -> {
            File f = Arquivos.escolherParaAbrir(this, "Importar pacientes (CSV)");
            if (f != null) {
                importar(f);
            }
        });
        c.gridy = 7;
        add(importar, c);

        c.gridx = 0; c.gridy = 8; c.gridwidth = 2;
        add(status, c);

        c.gridy = 9; c.weighty = 1; c.fill = GridBagConstraints.VERTICAL;
        add(new JLabel(" "), c);
    }

    private void linha(GridBagConstraints c, int y, String rotulo, int tecla, JTextField campo) {
        JLabel l = new JLabel(rotulo);
        l.setLabelFor(campo);
        l.setDisplayedMnemonic(tecla);
        c.gridx = 0; c.gridy = y;
        add(l, c);
        c.gridx = 1;
        add(campo, c);
    }

    private void cadastrar() {
        String n;
        LocalDate data;
        try {
            n = Validacao.obrigatorio("Nome", nome.getText());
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
                            + "\nUse \"Criar acesso de paciente já cadastrado\" para tentar de novo.";
                }
            }
            return new Object[] {criado, aviso};
        }, r -> {
            PacienteDto p = (PacienteDto) r[0];
            status.setText("Paciente " + p.nome() + " cadastrado com o número " + p.id()
                    + (login != null && r[1] == null ? " (acesso criado)" : "")
                    + ". Já pode registrar os sinais vitais na aba \"Sinais vitais\".");
            if (r[1] != null) {
                Mensagens.erro(this, (String) r[1]);
            }
            nome.setText("");
            nascimento.setText("");
            usuario.setText("");
            senhaAcesso.setText("");
            nome.requestFocusInWindow();
            // recarrega a lista e deixa o novo paciente selecionado nas outras abas
            Tarefas.executar(api::listarPacientes, lista -> {
                modelo.definir(lista);
                modelo.selecionarPorId(p.id());
            }, e -> Mensagens.erro(this, e.getMessage()));
        }, e -> {
            status.setText(" ");
            Mensagens.erro(this, e.getMessage());
        }, cadastrar);
    }

    /** Dá acesso (login e senha) a um paciente que já está cadastrado, por exemplo vindo de um CSV. */
    private void criarAcessoParaExistente() {
        if (modelo.getSize() == 0) {
            Mensagens.erro(this, "Não há pacientes cadastrados. Cadastre o paciente primeiro.");
            return;
        }
        JComboBox<PacienteDto> escolha = new JComboBox<>(modelo);
        JTextField login = new JTextField(16);
        JPasswordField senha = new JPasswordField(16);
        JPasswordField repete = new JPasswordField(16);
        Object[] campos = {"Paciente", escolha, "Login (3 a 30 caracteres)", login,
                "Senha (6 a 72 caracteres)", senha, "Repita a senha", repete};
        if (JOptionPane.showConfirmDialog(this, campos, "Criar acesso do paciente",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        PacienteDto p = (PacienteDto) escolha.getSelectedItem();
        String l;
        String s;
        try {
            l = Validacao.login(login.getText());
            s = Validacao.senhaNova(new String(senha.getPassword()), new String(repete.getPassword()));
        } catch (IllegalArgumentException e) {
            Mensagens.erro(this, e.getMessage());
            return;
        }
        status.setText("Criando acesso...");
        Tarefas.executar(() -> { api.criarAcessoPaciente(l, s, p.id()); return Boolean.TRUE; },
                ok -> status.setText("Acesso \"" + l + "\" criado para " + p.nome() + "."),
                e -> { status.setText(" "); Mensagens.erro(this, e.getMessage()); }, criarAcesso);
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
                    if (e.getStatus() == 0) {      // API fora do ar: não adianta continuar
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
            status.setText(resumo.substring(resumo.indexOf('\n') + 1));
            Tarefas.executar(api::listarPacientes, modelo::definir, e -> Mensagens.erro(this, e.getMessage()));
            Arquivos.mostrarResumo(this, "Importação de pacientes", resumo, rejeitadas);
        }, e -> {
            status.setText(" ");
            Mensagens.erro(this, e.getMessage());
        }, importar, cadastrar);
    }
}
