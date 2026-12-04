package com.health.prontuario.ui;

import com.health.prontuario.client.ApiClient;
import com.health.prontuario.client.Perfil;
import com.health.prontuario.client.UsuarioLogado;
import com.health.prontuario.files.ArquivoConfiguracoes;
import com.health.prontuario.files.Configuracoes;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.KeyStroke;

/**
 * Janela principal moderna com Sidebar lateral de navegação e CardLayout por perfil.
 */
public class MainFrame extends JFrame {

    private Configuracoes configuracoes;
    private PainelAlertas painelAlertas;
    private PainelPerfil painelPerfil;
    private Cabecalho cabecalho;
    private JLabel sidebarNome;
    private JLabel sidebarAvatar;
    private final Animacoes.PainelTransicao areaConteudo = new Animacoes.PainelTransicao();
    private final List<JButton> botoesSidebar = new ArrayList<>();
    private JButton botaoAtivo;

    public MainFrame(ApiClient api, UsuarioLogado usuario, ArquivoConfiguracoes arquivoConfig,
                     Configuracoes configuracoes, Runnable aoTrocarUsuario) {
        super(Tema.NOME + " | " + usuario.nomeExibicao() + " (" + usuario.perfil() + ")");
        setIconImages(java.util.List.of(Tema.icone(16), Tema.icone(32), Tema.icone(64)));
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        this.configuracoes = configuracoes;
        ModeloPacientes pacientes = new ModeloPacientes();

        JPanel sidebar = criarSidebar(usuario, aoTrocarUsuario);
        areaConteudo.setBackground(Tema.FUNDO);

        switch (usuario.perfil()) {
            case Perfil.RECEPCAO -> {
                adicionarSecao(sidebar, "Triagem & Pacientes", new PainelCadastro(api, pacientes));
                adicionarSecao(sidebar, "Agenda de Consultas", new PainelAgenda(api, pacientes));
                carregarPacientes(api, pacientes);
            }
            case Perfil.MEDICO -> {
                painelAlertas = new PainelAlertas(api, pacientes, configuracoes.intervaloAlertasSeg());
                adicionarSecao(sidebar, "Prontuário Clínico", new PainelProntuario(api, pacientes));
                adicionarSecao(sidebar, "Sinais Vitais & IMC", new PainelSinais(api, pacientes));
                adicionarSecao(sidebar, "Painel de Alertas", painelAlertas);
                adicionarSecao(sidebar, "Agenda Clínica", new PainelAgenda(api, pacientes));
                carregarPacientes(api, pacientes);
            }
            case Perfil.PACIENTE -> {
                if (usuario.pacienteId() == null) {
                    JPanel vazio = new PainelCard(new BorderLayout(), 24, 24);
                    vazio.add(new JLabel("<html><b>Seu usuário ainda não está vinculado a um prontuário.</b><br><br>"
                            + "Procure a recepção para concluir o vínculo.</html>"), BorderLayout.NORTH);
                    JPanel wrap = new JPanel(new BorderLayout());
                    wrap.setBackground(Tema.FUNDO);
                    wrap.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
                    wrap.add(vazio, BorderLayout.NORTH);
                    adicionarSecao(sidebar, "Meu Histórico", wrap);
                } else {
                    adicionarSecao(sidebar, "Histórico & Receitas", new PainelProntuario(api, usuario.pacienteId()));
                    adicionarSecao(sidebar, "Meus Sinais Vitais", new PainelMeusSinais(api, usuario.pacienteId()));
                    adicionarSecao(sidebar, "Minha Agenda", new PainelAgenda(api, usuario.pacienteId()));
                }
            }
            default -> adicionarSecao(sidebar, "Sem Acesso", new JLabel("Perfil sem telas disponíveis: " + usuario.perfil()));
        }

        painelPerfil = new PainelPerfil(api, usuario, atualizado -> {
            setTitle(Tema.NOME + " | " + atualizado.nomeExibicao() + " (" + atualizado.perfil() + ")");
            if (cabecalho != null) {
                cabecalho.definirUsuario(atualizado.nomeExibicao() + "  •  " + atualizado.perfil());
            }
            if (sidebarNome != null) {
                sidebarNome.setText(atualizado.nomeExibicao());
            }
            if (sidebarAvatar != null) {
                sidebarAvatar.setText(iniciais(atualizado.nomeExibicao()));
            }
        });
        adicionarSecao(sidebar, "Meu Perfil & Senha", painelPerfil);

        sidebar.add(Box.createVerticalGlue());

        javax.swing.JSeparator sep = new javax.swing.JSeparator();
        sep.setMaximumSize(new Dimension(210, 1));
        sep.setForeground(new Color(255, 255, 255, 45));
        sidebar.add(sep);
        sidebar.add(Box.createVerticalStrut(6));

        JButton btnTrocar = criarBotaoAcaoSidebar("Trocar usuário", () -> {
            dispose();
            aoTrocarUsuario.run();
        });
        sidebar.add(btnTrocar);
        sidebar.add(Box.createVerticalStrut(6));

        JPanel rodape = new JPanel(new BorderLayout());
        rodape.setBackground(Tema.PRIMARIA);
        rodape.setBorder(BorderFactory.createEmptyBorder(8, 20, 8, 20));
        JLabel aviso = new JLabel("Prontuário Eletrônico Integrado  •  Acesso controlado por perfil e criptografia AES-256/GCM.");
        aviso.setFont(Tema.escolherFonte(Font.PLAIN, 12));
        aviso.setForeground(Color.WHITE);
        rodape.add(aviso, BorderLayout.WEST);

        cabecalho = new Cabecalho(usuario.nomeExibicao() + "  •  " + usuario.perfil(), 64);
        setJMenuBar(criarMenu(api, arquivoConfig, aoTrocarUsuario));
        getContentPane().setBackground(Tema.FUNDO);
        add(cabecalho, BorderLayout.NORTH);
        add(sidebar, BorderLayout.WEST);
        add(areaConteudo, BorderLayout.CENTER);
        add(rodape, BorderLayout.SOUTH);

        if (!botoesSidebar.isEmpty()) {
            selecionarBotao(botoesSidebar.get(0));
        }

        setMinimumSize(new Dimension(980, 650));
        setSize(1160, 760);
        setLocationRelativeTo(null);
    }

    private JPanel criarSidebar(UsuarioLogado usuario, Runnable aoTrocarUsuario) {
        JPanel sidebar = new JPanel();
        sidebar.setBackground(Tema.PRIMARIA_ESCURA);
        sidebar.setPreferredSize(new Dimension(245, 0));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(BorderFactory.createEmptyBorder(16, 12, 16, 12));

        // Cartão de perfil do usuário autenticado
        JPanel cardUser = new JPanel(new BorderLayout(10, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(255, 255, 255, 22));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        cardUser.setOpaque(false);
        cardUser.setAlignmentX(Component.LEFT_ALIGNMENT);
        cardUser.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        cardUser.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        sidebarAvatar = new JLabel(iniciais(usuario.nomeExibicao()), JLabel.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Tema.LIMA);
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        sidebarAvatar.setPreferredSize(new Dimension(38, 38));
        sidebarAvatar.setMinimumSize(new Dimension(38, 38));
        sidebarAvatar.setFont(Tema.escolherFonte(Font.BOLD, 13));
        sidebarAvatar.setForeground(Tema.PRIMARIA_ESCURA);
        cardUser.add(sidebarAvatar, BorderLayout.WEST);

        JPanel infoUser = new JPanel();
        infoUser.setOpaque(false);
        infoUser.setLayout(new BoxLayout(infoUser, BoxLayout.Y_AXIS));
        sidebarNome = new JLabel(usuario.nomeExibicao());
        sidebarNome.setFont(Tema.escolherFonte(Font.BOLD, 13));
        sidebarNome.setForeground(Color.WHITE);
        JLabel cargoUser = new JLabel(usuario.perfil());
        cargoUser.setFont(Tema.escolherFonte(Font.BOLD, 10));
        cargoUser.setForeground(Tema.LIMA);
        infoUser.add(sidebarNome);
        infoUser.add(Box.createVerticalStrut(2));
        infoUser.add(cargoUser);
        cardUser.add(infoUser, BorderLayout.CENTER);
        sidebar.add(cardUser);
        sidebar.add(Box.createVerticalStrut(16));

        JLabel tituloNav = new JLabel("NAVEGAÇÃO");
        tituloNav.setFont(Tema.escolherFonte(Font.BOLD, 11));
        tituloNav.setForeground(Tema.LIMA);
        tituloNav.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));
        tituloNav.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(tituloNav);
        return sidebar;
    }

    private static String iniciais(String nome) {
        if (nome == null || nome.isBlank()) {
            return "U";
        }
        String[] partes = nome.trim().split("\\s+");
        if (partes.length == 1) {
            return partes[0].substring(0, Math.min(2, partes[0].length())).toUpperCase(java.util.Locale.ROOT);
        }
        return (partes[0].substring(0, 1) + partes[partes.length - 1].substring(0, 1)).toUpperCase(java.util.Locale.ROOT);
    }

    private void adicionarSecao(JPanel sidebar, String titulo, Component painel) {
        areaConteudo.adicionarTela(titulo, painel);
        final float[] hover = {0f};
        JButton btn = new JButton(titulo) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean ativo = (this == botaoAtivo);
                if (ativo) {
                    g2.setColor(Tema.LIMA);
                    g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                    g2.setColor(Tema.PRIMARIA_ESCURA);
                    g2.fillRoundRect(4, 9, 4, Math.max(8, getHeight() - 18), 4, 4);
                } else if (hover[0] > 0.01f) {
                    g2.setColor(new Color(255, 255, 255, Math.round(hover[0] * 32)));
                    g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                }
                g2.dispose();
                setForeground(ativo ? Tema.ESCURO : Color.WHITE);
                super.paintComponent(g);
            }
        };
        Animacoes.vincularHover(btn, v -> hover[0] = v);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setFocusPainted(false);
        btn.setRolloverEnabled(true);
        btn.setHorizontalAlignment(JButton.LEFT);
        btn.setFont(Tema.escolherFonte(Font.BOLD, 13));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        btn.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 14));
        btn.addActionListener(e -> {
            areaConteudo.mostrarTela(titulo);
            selecionarBotao(btn);
            if (painel == painelPerfil && painelPerfil != null) {
                painelPerfil.recarregarResumoClinico();
            }
        });
        botoesSidebar.add(btn);
        sidebar.add(btn);
        sidebar.add(Box.createVerticalStrut(6));
    }

    private JButton criarBotaoAcaoSidebar(String texto, Runnable acao) {
        final float[] hover = {0f};
        JButton btn = new JButton(texto) {
            @Override
            protected void paintComponent(Graphics g) {
                if (hover[0] > 0.01f) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(255, 255, 255, Math.round(hover[0] * 28)));
                    g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        Animacoes.vincularHover(btn, v -> hover[0] = v);
        btn.setHorizontalAlignment(JButton.LEFT);
        btn.setFont(Tema.escolherFonte(Font.BOLD, 12));
        btn.setForeground(new Color(0xCDEBE8));
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setRolloverEnabled(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btn.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        btn.addActionListener(e -> acao.run());
        return btn;
    }

    private void selecionarBotao(JButton btn) {
        this.botaoAtivo = btn;
        for (JButton b : botoesSidebar) {
            b.repaint();
        }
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
        barra.setBackground(Tema.CARD);
        barra.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.BORDA));
        barra.add(sessao);
        return barra;
    }

    private void carregarPacientes(ApiClient api, ModeloPacientes pacientes) {
        Tarefas.executar(api::listarPacientes, pacientes::definir,
                e -> Mensagens.erro(this, "Não foi possível carregar a lista de pacientes.\n" + e.getMessage()));
    }
}
