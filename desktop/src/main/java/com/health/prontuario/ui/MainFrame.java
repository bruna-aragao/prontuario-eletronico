package com.health.prontuario.ui;

import com.health.prontuario.client.ApiClient;
import com.health.prontuario.client.Perfil;
import com.health.prontuario.client.UsuarioLogado;
import com.health.prontuario.files.ArquivoConfiguracoes;
import com.health.prontuario.files.Configuracoes;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.KeyEvent;
import java.awt.event.WindowEvent;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JTabbedPane;
import javax.swing.KeyStroke;

/** Janela principal: as abas mudam conforme o perfil de quem entrou. */
public class MainFrame extends JFrame {

    private Configuracoes configuracoes;
    private PainelAlertas painelAlertas;

    public MainFrame(ApiClient api, UsuarioLogado usuario, ArquivoConfiguracoes arquivoConfig,
                     Configuracoes configuracoes, Runnable aoTrocarUsuario) {
        super(Tema.NOME + " | " + usuario.login() + " (" + usuario.perfil() + ")");
        setIconImages(java.util.List.of(Tema.icone(16), Tema.icone(32), Tema.icone(64)));
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        this.configuracoes = configuracoes;
        ModeloPacientes pacientes = new ModeloPacientes();
        JTabbedPane abas = new JTabbedPane();

        switch (usuario.perfil()) {
            case Perfil.RECEPCAO -> {
                abas.addTab("Triagem inicial", new PainelCadastro(api, pacientes));
                abas.addTab("Agenda", new PainelAgenda(api, pacientes));
                abas.setMnemonicAt(0, KeyEvent.VK_1);
                abas.setMnemonicAt(1, KeyEvent.VK_2);
                carregarPacientes(api, pacientes);
            }
            case Perfil.MEDICO -> {
                painelAlertas = new PainelAlertas(api, pacientes, configuracoes.intervaloAlertasSeg());
                abas.addTab("Prontuário", new PainelProntuario(api, pacientes));
                abas.addTab("Sinais vitais", new PainelSinais(api, pacientes));
                abas.addTab("Alertas", painelAlertas);
                abas.addTab("Agenda", new PainelAgenda(api, pacientes));
                abas.setMnemonicAt(0, KeyEvent.VK_1);
                abas.setMnemonicAt(1, KeyEvent.VK_2);
                abas.setMnemonicAt(2, KeyEvent.VK_3);
                abas.setMnemonicAt(3, KeyEvent.VK_4);
                carregarPacientes(api, pacientes);
            }
            case Perfil.PACIENTE -> {
                if (usuario.pacienteId() == null) {
                    abas.addTab("Meu histórico", new JLabel(
                            "<html>Seu usuário ainda não está vinculado a um prontuário.<br>"
                                    + "Procure a recepção para concluir o cadastro.</html>"));
                } else {
                    abas.addTab("Meu histórico", new PainelProntuario(api, usuario.pacienteId()));
                }
            }
            default -> abas.addTab("Sem acesso", new JLabel("Perfil sem telas disponíveis: " + usuario.perfil()));
        }

        JLabel aviso = new JLabel("Dados fictícios. Os alertas são triagem simulada e não substituem "
                + "avaliação clínica.");
        aviso.setFont(Tema.escolherFonte(java.awt.Font.PLAIN, 12));
        aviso.setForeground(Tema.TEXTO_SUAVE);
        aviso.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Tema.BORDA),
                BorderFactory.createEmptyBorder(6, 16, 6, 16)));

        setJMenuBar(criarMenu(api, arquivoConfig, aoTrocarUsuario));
        add(new Cabecalho(usuario.login() + "  |  " + usuario.perfil(), 64), BorderLayout.NORTH);
        add(abas, BorderLayout.CENTER);
        add(aviso, BorderLayout.SOUTH);
        setMinimumSize(new Dimension(820, 520));
        setSize(980, 640);
        setLocationRelativeTo(null);
    }

    private JMenuBar criarMenu(ApiClient api, ArquivoConfiguracoes arquivoConfig, Runnable aoTrocarUsuario) {
        JMenu sessao = new JMenu("Sessão");
        sessao.setMnemonic(KeyEvent.VK_S);

        JMenuItem senha = new JMenuItem("Alterar senha...");
        senha.setMnemonic(KeyEvent.VK_A);
        senha.addActionListener(e -> new DialogoSenha(this, api).setVisible(true));

        JMenuItem trocar = new JMenuItem("Trocar usuário");
        trocar.setMnemonic(KeyEvent.VK_T);
        trocar.addActionListener(e -> {
            dispose();
            aoTrocarUsuario.run();
        });

        JMenuItem config = new JMenuItem("Configurações...");
        config.setMnemonic(KeyEvent.VK_C);
        config.addActionListener(e -> new DialogoConfiguracoes(this, arquivoConfig, configuracoes, nova -> {
            configuracoes = nova;
            if (painelAlertas != null) {
                painelAlertas.definirIntervalo(nova.intervaloAlertasSeg());
            }
        }).setVisible(true));

        JMenuItem sair = new JMenuItem("Sair");
        sair.setMnemonic(KeyEvent.VK_R);
        sair.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q, java.awt.event.InputEvent.CTRL_DOWN_MASK));
        sair.addActionListener(e -> dispatchEvent(new WindowEvent(this, WindowEvent.WINDOW_CLOSING)));

        sessao.add(senha);
        sessao.add(config);
        sessao.add(trocar);
        sessao.add(sair);
        JMenuBar barra = new JMenuBar();
        barra.add(sessao);
        return barra;
    }

    private void carregarPacientes(ApiClient api, ModeloPacientes pacientes) {
        Tarefas.executar(api::listarPacientes, pacientes::definir,
                e -> Mensagens.erro(this, "Não foi possível carregar a lista de pacientes.\n" + e.getMessage()));
    }
}
