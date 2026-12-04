package com.health.prontuario.ui;

import com.health.prontuario.client.ApiClient;
import com.health.prontuario.files.ArquivoConfiguracoes;
import com.health.prontuario.files.Configuracoes;
import com.health.prontuario.util.Validacao;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.time.LocalDate;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JSeparator;
import javax.swing.JTextField;
import javax.swing.JToggleButton;

/**
 * Launcher moderno em 2 colunas:
 * Esquerda: seleção de perfil (Paciente, Recepção, Médico) e identidade visual.
 * Direita: login limpo, autocadastro exclusivo para pacientes e conexão recolhível.
 */
public class LoginFrame extends JFrame {

    private enum PerfilEntrada {
        PACIENTE("Sou Paciente", "Acesse histórico, receitas, sinais e agendamentos"),
        RECEPCAO("Recepção", "Cadastro de pacientes e gestão da agenda"),
        MEDICO("Médico", "Prontuário clínico, exames, receitas e monitoramento");

        final String titulo;
        final String descricao;

        PerfilEntrada(String titulo, String descricao) {
            this.titulo = titulo;
            this.descricao = descricao;
        }
    }

    private final JTextField usuario = new JTextField(20);
    private final JPasswordField senha = new JPasswordField(20);
    private final JTextField endereco;
    private final JButton entrar = new BotaoPrimario("Entrar  →");
    private final JButton criarContaPaciente = new BotaoSecundario("Primeiro acesso? Criar conta de paciente");
    private final JLabel avisoColaborador = new JLabel(
            "<html><body style='width:380px'>Colaboradores (Recepção/Médico): acesso criado pela TI.</body></html>");
    private final JLabel mensagem = new JLabel(" ");
    private final JLabel subtituloForm = new JLabel(" ");
    private final ArquivoConfiguracoes arquivoConfig;
    private final Configuracoes configuracoes;

    public LoginFrame(ArquivoConfiguracoes arquivoConfig, Configuracoes configuracoes) {
        super(Tema.NOME + " | Acesso");
        this.arquivoConfig = arquivoConfig;
        this.configuracoes = configuracoes;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setIconImages(java.util.List.of(Tema.icone(16), Tema.icone(32), Tema.icone(64)));

        endereco = new JTextField(configuracoes.enderecoApi(), 20);
        if (configuracoes.ultimoUsuario() != null) {
            usuario.setText(configuracoes.ultimoUsuario());
        }
        Tema.estilizarCampos(usuario, senha, endereco);
        Tema.placeholder(usuario, "Ex.: felipe, bruna ou arthur");
        Tema.placeholder(senha, "Digite sua senha");

        JPanel faixaLima = new JPanel(new BorderLayout());
        faixaLima.setBackground(Tema.LIMA);
        faixaLima.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.LIMA_ESCURA),
                BorderFactory.createEmptyBorder(6, 22, 6, 22)));
        JLabel topoEsq = new JLabel("PORTAL DE SAÚDE  •  PRONTUÁRIO ELETRÔNICO");
        topoEsq.setFont(Tema.escolherFonte(Font.BOLD, 11));
        topoEsq.setForeground(Tema.ESCURO);
        faixaLima.add(topoEsq, BorderLayout.WEST);

        JPanel heroEsquerda = criarPainelEsquerda();
        JPanel formDireita = criarPainelDireita();

        JPanel centro = new JPanel(new BorderLayout());
        centro.setBackground(Tema.FUNDO);
        centro.setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));
        JPanel container = new PainelCard(new BorderLayout(0, 0), 0, 0);
        container.add(heroEsquerda, BorderLayout.WEST);
        container.add(Tema.scrollLimpo(formDireita), BorderLayout.CENTER);
        centro.add(container, BorderLayout.CENTER);

        JPanel raiz = new JPanel(new BorderLayout());
        raiz.setBackground(Tema.FUNDO);
        raiz.add(faixaLima, BorderLayout.NORTH);
        raiz.add(centro, BorderLayout.CENTER);

        setContentPane(raiz);
        getRootPane().setDefaultButton(entrar);
        setMinimumSize(new Dimension(880, 580));
        setSize(940, 610);
        setLocationRelativeTo(null);
        atualizarPerfilSelecionado(PerfilEntrada.PACIENTE);

        if (configuracoes.ultimoUsuario() != null) {
            addWindowListener(new java.awt.event.WindowAdapter() {
                @Override public void windowOpened(java.awt.event.WindowEvent e) {
                    senha.requestFocusInWindow();
                }
            });
        }
    }

    private JPanel criarPainelEsquerda() {
        Animacoes.PainelHeroAnimado esq = new Animacoes.PainelHeroAnimado();
        esq.setPreferredSize(new Dimension(355, 0));
        esq.setLayout(new BoxLayout(esq, BoxLayout.Y_AXIS));
        esq.setBorder(BorderFactory.createEmptyBorder(26, 24, 24, 24));

        JPanel marca = new JPanel(new BorderLayout(12, 0));
        marca.setOpaque(false);
        marca.setAlignmentX(LEFT_ALIGNMENT);
        marca.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        marca.add(new JLabel(new ImageIcon(Tema.icone(44))), BorderLayout.WEST);
        JLabel nome = new JLabel("<html><b>" + Tema.NOME + "</b><br><span style='font-size:10px;color:#CDEBE8'>"
                + Tema.SUBTITULO + "</span></html>");
        nome.setFont(Tema.escolherFonte(Font.BOLD, 18));
        nome.setForeground(Color.WHITE);
        marca.add(nome, BorderLayout.CENTER);
        esq.add(marca);
        esq.add(Box.createVerticalStrut(24));

        JLabel tituloPerfis = new JLabel("COMO DESEJA ENTRAR?");
        tituloPerfis.setFont(Tema.escolherFonte(Font.BOLD, 11));
        tituloPerfis.setForeground(Tema.LIMA);
        tituloPerfis.setAlignmentX(LEFT_ALIGNMENT);
        esq.add(tituloPerfis);
        esq.add(Box.createVerticalStrut(10));

        ButtonGroup grupo = new ButtonGroup();
        for (PerfilEntrada perfil : PerfilEntrada.values()) {
            JToggleButton btn = criarBotaoPerfil(perfil, perfil == PerfilEntrada.PACIENTE);
            grupo.add(btn);
            esq.add(btn);
            esq.add(Box.createVerticalStrut(10));
        }

        esq.add(Box.createVerticalGlue());
        JPanel barraSegura = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        barraSegura.setOpaque(false);
        barraSegura.setAlignmentX(LEFT_ALIGNMENT);
        barraSegura.add(new Animacoes.PulsoIndicador(Tema.LIMA));
        JLabel seguranca = new JLabel("<html>Conexão protegida e controle estrito por perfil.</html>");
        seguranca.setFont(Tema.escolherFonte(Font.PLAIN, 11));
        seguranca.setForeground(new Color(0xBEE3E0));
        barraSegura.add(seguranca);
        esq.add(barraSegura);
        return esq;
    }

    private JToggleButton criarBotaoPerfil(PerfilEntrada perfil, boolean selecionado) {
        final float[] hover = {0f};
        JToggleButton btn = new JToggleButton("<html><b>" + perfil.titulo + "</b><br>"
                + "<span style='font-size:10px;'>" + perfil.descricao + "</span></html>", selecionado) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color base = isSelected() ? Tema.LIMA
                        : Animacoes.misturar(new Color(255, 255, 255, 24), new Color(255, 255, 255, 52), hover[0]);
                g2.setColor(base);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                if (isSelected()) {
                    g2.setColor(Color.WHITE);
                    g2.fillRoundRect(0, 10, 4, Math.max(8, getHeight() - 20), 4, 4);
                }
                g2.dispose();
                setForeground(isSelected() ? Tema.ESCURO : Color.WHITE);
                super.paintComponent(g);
            }
        };
        Animacoes.vincularHover(btn, v -> hover[0] = v);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setFocusPainted(false);
        btn.setRolloverEnabled(true);
        btn.setHorizontalAlignment(JToggleButton.LEFT);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setAlignmentX(LEFT_ALIGNMENT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        btn.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 14));
        btn.addActionListener(e -> atualizarPerfilSelecionado(perfil));
        return btn;
    }

    private JPanel criarPainelDireita() {
        JPanel dir = new JPanel(new GridBagLayout());
        dir.setOpaque(false);
        dir.setBorder(BorderFactory.createEmptyBorder(26, 32, 22, 32));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 4, 6, 4);
        c.anchor = GridBagConstraints.NORTHWEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1.0;

        JLabel chamada = new JLabel("Acesse sua conta");
        chamada.setFont(Tema.escolherFonte(Font.BOLD, 22));
        chamada.setForeground(Tema.PRIMARIA_ESCURA);
        c.gridx = 0; c.gridy = 0;
        dir.add(chamada, c);

        subtituloForm.setFont(Tema.escolherFonte(Font.PLAIN, 13));
        subtituloForm.setForeground(Tema.TEXTO_SUAVE);
        c.gridy = 1; c.insets = new Insets(0, 4, 14, 4);
        dir.add(subtituloForm, c);

        c.insets = new Insets(4, 4, 6, 4);
        c.gridy = 2; dir.add(Tema.campoComRotulo("Usuário", KeyEvent.VK_U, usuario), c);
        c.gridy = 3; dir.add(Tema.campoComRotulo("Senha", KeyEvent.VK_S, senha), c);

        JPanel painelApi = Tema.campoComRotulo("Endereço do servidor (API)", KeyEvent.VK_E, endereco);
        painelApi.setVisible(false);

        JCheckBox mostrarApi = new JCheckBox("Configurações de conexão (API)");
        mostrarApi.setOpaque(false);
        mostrarApi.setFont(Tema.escolherFonte(Font.PLAIN, 12));
        mostrarApi.setForeground(Tema.TEXTO_SUAVE);
        mostrarApi.addActionListener(e -> painelApi.setVisible(mostrarApi.isSelected()));

        c.gridy = 4; c.insets = new Insets(6, 4, 2, 4);
        dir.add(mostrarApi, c);
        c.gridy = 5; c.insets = new Insets(2, 4, 6, 4);
        dir.add(painelApi, c);

        entrar.setMnemonic(KeyEvent.VK_N);
        entrar.addActionListener(e -> entrar());
        c.gridy = 6; c.insets = new Insets(10, 4, 6, 4);
        dir.add(entrar, c);

        criarContaPaciente.addActionListener(e -> abrirCadastroPaciente());
        c.gridy = 7; c.insets = new Insets(4, 4, 4, 4);
        dir.add(criarContaPaciente, c);

        avisoColaborador.setFont(Tema.escolherFonte(Font.PLAIN, 12));
        avisoColaborador.setForeground(Tema.TEXTO_SUAVE);
        c.gridy = 8;
        dir.add(avisoColaborador, c);

        mensagem.setForeground(Tema.ERRO);
        mensagem.setFont(Tema.escolherFonte(Font.BOLD, 12));
        c.gridy = 9; c.insets = new Insets(6, 4, 0, 4);
        dir.add(mensagem, c);

        c.gridy = 10; c.weighty = 1.0; c.fill = GridBagConstraints.VERTICAL;
        dir.add(Box.createVerticalGlue(), c);

        return dir;
    }

    private void atualizarPerfilSelecionado(PerfilEntrada perfil) {
        subtituloForm.setText("<html><body style='width:380px'><b>" + perfil.titulo + ":</b> "
                + perfil.descricao + "</body></html>");
        boolean paciente = perfil == PerfilEntrada.PACIENTE;
        criarContaPaciente.setVisible(paciente);
        avisoColaborador.setVisible(!paciente);
        mensagem.setText(" ");
    }

    private void abrirCadastroPaciente() {
        JDialog d = new JDialog(this, "Criar conta de paciente", true);
        JTextField cNome = new JTextField(24);
        JTextField cNasc = new JTextField(12);
        JTextField cEmail = new JTextField(20);
        JTextField cTel = new JTextField(16);
        JTextField cLogin = new JTextField(18);
        JPasswordField cSenha = new JPasswordField(18);
        JPasswordField cConfirma = new JPasswordField(18);
        Tema.estilizarCampos(cNome, cNasc, cEmail, cTel, cLogin, cSenha, cConfirma);
        Tema.placeholder(cNome, "Nome completo do paciente");
        Tema.placeholder(cNasc, "dd/mm/aaaa");
        Tema.placeholder(cEmail, "nome@email.com");
        Tema.placeholder(cTel, "(00) 00000-0000");
        Tema.placeholder(cLogin, "3 a 30 caracteres (ex.: maria.s)");
        Tema.placeholder(cSenha, "Mínimo 6 caracteres");
        Tema.placeholder(cConfirma, "Repita a senha");

        JPanel card = new PainelCard(new GridBagLayout(), 20, 24);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 6, 5, 6);
        g.anchor = GridBagConstraints.NORTHWEST;
        g.fill = GridBagConstraints.HORIZONTAL;

        JLabel tit = new JLabel("Autocadastro do Paciente");
        tit.setFont(Tema.escolherFonte(Font.BOLD, 18));
        tit.setForeground(Tema.PRIMARIA_ESCURA);
        g.gridx = 0; g.gridy = 0; g.gridwidth = 2; g.weightx = 1.0;
        card.add(tit, g);

        g.gridy = 1;
        card.add(Tema.campoComRotulo("Nome completo *", KeyEvent.VK_N, cNome), g);

        g.gridwidth = 1;
        g.gridy = 2;
        g.gridx = 0; g.weightx = 0.4; card.add(Tema.campoComRotulo("Nascimento * (dd/mm/aaaa)", KeyEvent.VK_D, cNasc), g);
        g.gridx = 1; g.weightx = 0.6; card.add(Tema.campoComRotulo("Telefone", KeyEvent.VK_T, cTel), g);

        g.gridy = 3; g.gridx = 0; g.gridwidth = 2; g.weightx = 1.0;
        card.add(Tema.campoComRotulo("E-mail", KeyEvent.VK_E, cEmail), g);

        g.gridy = 4; g.insets = new Insets(10, 6, 4, 6);
        card.add(new JSeparator(), g);

        g.gridy = 5; g.insets = new Insets(2, 6, 4, 6);
        JLabel titAcesso = new JLabel("Credenciais de Acesso ao Portal");
        titAcesso.setFont(Tema.escolherFonte(Font.BOLD, 13));
        titAcesso.setForeground(Tema.PRIMARIA_ESCURA);
        card.add(titAcesso, g);

        g.gridy = 6; g.insets = new Insets(4, 6, 5, 6);
        card.add(Tema.campoComRotulo("Login de acesso *", KeyEvent.VK_L, cLogin), g);

        g.gridwidth = 1; g.gridy = 7;
        g.gridx = 0; g.weightx = 0.5; card.add(Tema.campoComRotulo("Senha *", KeyEvent.VK_S, cSenha), g);
        g.gridx = 1; g.weightx = 0.5; card.add(Tema.campoComRotulo("Repita a senha *", 0, cConfirma), g);

        JButton btnCriar = new BotaoPrimario("Criar minha conta");
        JButton btnCancelar = new BotaoSecundario("Cancelar");
        btnCancelar.addActionListener(ev -> d.dispose());
        btnCriar.addActionListener(ev -> {
            String n;
            LocalDate dt;
            String l;
            String s;
            try {
                n = Validacao.obrigatorio("Nome completo", cNome.getText());
                dt = Validacao.dataNascimento(cNasc.getText(), LocalDate.now());
                l = Validacao.login(cLogin.getText());
                s = Validacao.senhaNova(new String(cSenha.getPassword()), new String(cConfirma.getPassword()));
            } catch (IllegalArgumentException ex) {
                Mensagens.erro(d, ex.getMessage());
                return;
            }
            ApiClient apiPublica = new ApiClient(endereco.getText(), "", "");
            Tarefas.executar(() -> {
                apiPublica.registrarPacientePublico(n, dt, cEmail.getText(), cTel.getText(), l, s);
                return Boolean.TRUE;
            }, ok -> {
                d.dispose();
                usuario.setText(l);
                senha.setText("");
                senha.requestFocusInWindow();
                Mensagens.info(this, "Conta criada com sucesso! Informe sua senha para entrar no Portal do Paciente.");
            }, ex -> Mensagens.erro(d, ex.getMessage()), btnCriar);
        });

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.setOpaque(false);
        botoes.add(btnCancelar);
        botoes.add(btnCriar);
        g.gridx = 0; g.gridy = 8; g.gridwidth = 2; g.weightx = 1.0; g.insets = new Insets(14, 6, 4, 6);
        card.add(botoes, g);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(Tema.FUNDO);
        wrap.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        wrap.add(Tema.scrollLimpo(card), BorderLayout.CENTER);
        d.setContentPane(wrap);
        d.getRootPane().setDefaultButton(btnCriar);
        d.pack();
        d.setMinimumSize(new Dimension(540, 500));
        d.setLocationRelativeTo(this);
        d.setVisible(true);
    }

    private void entrar() {
        String login = usuario.getText().trim();
        char[] chars = senha.getPassword();
        String pass = new String(chars);
        java.util.Arrays.fill(chars, '\0');
        if (login.isEmpty() || pass.isEmpty()) {
            mensagem.setForeground(Tema.ERRO);
            mensagem.setText("Informe usuário e senha.");
            (login.isEmpty() ? usuario : senha).requestFocusInWindow();
            return;
        }
        if (endereco.getText().isBlank()) {
            mensagem.setForeground(Tema.ERRO);
            mensagem.setText("Informe o endereço da API nas configurações de conexão.");
            return;
        }
        ApiClient api = new ApiClient(endereco.getText(), login, pass);
        mensagem.setForeground(Tema.TEXTO_SUAVE);
        mensagem.setText("Autenticando...");
        Tarefas.executar(api::me, usuarioLogado -> {
            Configuracoes atual = configuracoes.comEndereco(api.getBaseUrl()).comUltimoUsuario(login);
            try {
                arquivoConfig.salvar(atual);
            } catch (java.io.IOException ex) {
                System.err.println("Não foi possível salvar config.bin: " + ex.getMessage());
            }
            new MainFrame(api, usuarioLogado, arquivoConfig, atual,
                    () -> new LoginFrame(arquivoConfig, atual).setVisible(true)).setVisible(true);
            dispose();
        }, e -> {
            mensagem.setForeground(Tema.ERRO);
            mensagem.setText("<html><body style='width:380px'>"
                    + e.getMessage().replace("\n", "<br>") + "</body></html>");
            senha.setText("");
            senha.requestFocusInWindow();
        }, entrar);
    }
}
