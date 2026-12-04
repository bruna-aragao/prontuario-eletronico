package com.health.prontuario.ui;

import com.health.prontuario.client.ApiClient;
import com.health.prontuario.files.ArquivoConfiguracoes;
import com.health.prontuario.files.Configuracoes;
import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/** Tela de entrada: usuário, senha e endereço da API. Enter confirma. */
public class LoginFrame extends JFrame {

    private final JTextField usuario = new JTextField(16);
    private final JPasswordField senha = new JPasswordField(16);
    private final JTextField endereco;
    private final JButton entrar = new BotaoPrimario("Entrar");
    private final JLabel mensagem = new JLabel(" ");
    private final ArquivoConfiguracoes arquivoConfig;
    private final Configuracoes configuracoes;

    /** @param configuracoes valores lidos do config.bin (endereço da API e último usuário) */
    public LoginFrame(ArquivoConfiguracoes arquivoConfig, Configuracoes configuracoes) {
        super(Tema.NOME + " | Entrar");
        this.arquivoConfig = arquivoConfig;
        this.configuracoes = configuracoes;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setIconImages(java.util.List.of(Tema.icone(16), Tema.icone(32), Tema.icone(64)));
        endereco = new JTextField(configuracoes.enderecoApi(), 22);
        if (configuracoes.ultimoUsuario() != null) {
            usuario.setText(configuracoes.ultimoUsuario());
        }

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(22, 32, 24, 32));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.WEST;

        JLabel chamada = new JLabel("Entre para continuar");
        chamada.setFont(Tema.escolherFonte(java.awt.Font.BOLD, 16));
        chamada.setForeground(Tema.PRIMARIA_ESCURA);
        c.gridx = 0; c.gridy = 0; c.gridwidth = 2;
        form.add(chamada, c);
        c.gridwidth = 1;

        linha(form, c, 1, "Usuário", KeyEvent.VK_U, usuario);
        linha(form, c, 2, "Senha", KeyEvent.VK_S, senha);
        linha(form, c, 3, "Endereço da API", KeyEvent.VK_E, endereco);

        entrar.setMnemonic(KeyEvent.VK_N);
        entrar.addActionListener(e -> entrar());
        c.gridx = 1; c.gridy = 4; c.insets = new Insets(14, 6, 6, 6);
        form.add(entrar, c);

        mensagem.setForeground(Tema.ERRO);
        c.gridx = 0; c.gridy = 5; c.gridwidth = 2; c.insets = new Insets(6, 6, 6, 6);
        form.add(mensagem, c);

        JPanel raiz = new JPanel(new java.awt.BorderLayout());
        raiz.add(new Cabecalho(null, 96), java.awt.BorderLayout.NORTH);
        raiz.add(form, java.awt.BorderLayout.CENTER);
        setContentPane(raiz);
        getRootPane().setDefaultButton(entrar);   // Enter em qualquer campo aciona "Entrar"
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
        if (configuracoes.ultimoUsuario() != null) {
            addWindowListener(new java.awt.event.WindowAdapter() {
                @Override public void windowOpened(java.awt.event.WindowEvent e) {
                    senha.requestFocusInWindow();
                }
            });
        }
    }

    private void linha(JPanel p, GridBagConstraints c, int y, String rotulo, int tecla, JTextField campo) {
        JLabel l = new JLabel(rotulo);
        l.setLabelFor(campo);
        l.setDisplayedMnemonic(tecla);
        c.gridx = 0; c.gridy = y;
        p.add(l, c);
        c.gridx = 1;
        p.add(campo, c);
    }

    private void entrar() {
        String login = usuario.getText().trim();
        char[] chars = senha.getPassword();
        String pass = new String(chars);
        java.util.Arrays.fill(chars, '\0');
        if (login.isEmpty() || pass.isEmpty()) {
            mensagem.setText("Informe usuário e senha.");
            (login.isEmpty() ? usuario : senha).requestFocusInWindow();
            return;
        }
        if (endereco.getText().isBlank()) {
            mensagem.setText("Informe o endereço da API, por exemplo http://localhost:8080.");
            endereco.requestFocusInWindow();
            return;
        }
        ApiClient api = new ApiClient(endereco.getText(), login, pass);
        mensagem.setForeground(Tema.TEXTO_SUAVE);
        mensagem.setText("Entrando...");
        Tarefas.executar(api::me, usuarioLogado -> {
            Configuracoes atual = configuracoes.comEndereco(api.getBaseUrl()).comUltimoUsuario(login);
            try {
                arquivoConfig.salvar(atual);          // lembra endereço e usuário (nunca a senha)
            } catch (java.io.IOException ex) {
                System.err.println("Não foi possível salvar config.bin: " + ex.getMessage());
            }
            new MainFrame(api, usuarioLogado, arquivoConfig, atual,
                    () -> new LoginFrame(arquivoConfig, atual).setVisible(true)).setVisible(true);
            dispose();
        }, e -> {
            mensagem.setForeground(Tema.ERRO);
            mensagem.setText("<html>" + e.getMessage().replace("\n", "<br>") + "</html>");
            senha.setText("");
            senha.requestFocusInWindow();
            pack();
        }, entrar);
    }
}
