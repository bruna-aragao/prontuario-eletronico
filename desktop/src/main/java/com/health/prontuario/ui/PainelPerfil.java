package com.health.prontuario.ui;

import com.health.prontuario.client.ApiClient;
import com.health.prontuario.client.Perfil;
import com.health.prontuario.client.UsuarioLogado;
import com.health.prontuario.util.Validacao;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/**
 * Tela de perfil do usuário autenticado: grade limpa em 2 colunas com rótulos acima dos campos,
 * validação amigável e rolagem garantida para editar dados pessoais e senha.
 */
public class PainelPerfil extends JPanel {

    private final ApiClient api;
    private final Consumer<UsuarioLogado> aoAtualizar;
    private UsuarioLogado usuario;

    private final JTextField nomeExibicao = new JTextField(26);
    private final JTextField email = new JTextField(22);
    private final JTextField telefone = new JTextField(16);
    private final JTextField registroProfissional = new JTextField(16);
    private final JTextField contatoEmergencia = new JTextField(22);
    private final JTextField endereco = new JTextField(24);
    private final JLabel lblTipoSangue = new JLabel();
    private final JLabel lblAlergias = new JLabel();
    private final JLabel lblComorbidades = new JLabel();
    private final JButton salvar = new BotaoPrimario("Salvar alterações");
    private final JButton alterarSenha = new BotaoSecundario("Alterar minha senha...");
    private final JLabel status = new JLabel(" ");

    public PainelPerfil(ApiClient api, UsuarioLogado usuarioInicial) {
        this(api, usuarioInicial, null);
    }

    public PainelPerfil(ApiClient api, UsuarioLogado usuarioInicial, Consumer<UsuarioLogado> aoAtualizar) {
        super(new BorderLayout());
        this.api = api;
        this.usuario = usuarioInicial;
        this.aoAtualizar = aoAtualizar;
        setBackground(Tema.FUNDO);
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        Tema.estilizarCampos(nomeExibicao, email, telefone, registroProfissional, contatoEmergencia, endereco);
        Tema.placeholder(nomeExibicao, "Digite seu nome completo");
        Tema.placeholder(email, "nome@email.com");
        Tema.placeholder(telefone, "(00) 00000-0000");
        Tema.placeholder(registroProfissional, "Ex.: CRM-SE 1234");
        Tema.placeholder(contatoEmergencia, "Nome e telefone de um familiar");
        Tema.placeholder(endereco, "Rua, número, bairro e cidade");

        JPanel container = new JPanel();
        container.setOpaque(false);
        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));

        JPanel cardDados = new PainelCard(new GridBagLayout(), 20, 24);
        cardDados.setAlignmentX(LEFT_ALIGNMENT);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 6, 5, 6);
        c.anchor = GridBagConstraints.NORTHWEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        JLabel titulo = new JLabel("Meus Dados Cadastrais");
        titulo.setFont(Tema.escolherFonte(Font.BOLD, 18));
        titulo.setForeground(Tema.PRIMARIA_ESCURA);
        c.gridx = 0; c.gridy = 0; c.gridwidth = 2; c.weightx = 1.0;
        cardDados.add(titulo, c);

        JLabel sub = new JLabel("Login: " + usuario.login() + "  •  Perfil: " + usuario.perfil());
        sub.setFont(Tema.escolherFonte(Font.BOLD, 12));
        sub.setForeground(Tema.TEXTO_SUAVE);
        c.gridy = 1; c.insets = new Insets(0, 6, 12, 6);
        cardDados.add(sub, c);

        c.gridy = 2; c.insets = new Insets(4, 6, 6, 6);
        cardDados.add(Tema.campoComRotulo("Nome completo *", KeyEvent.VK_N, nomeExibicao), c);

        c.gridwidth = 1;
        c.gridy = 3;
        c.gridx = 0; c.weightx = 0.6;
        cardDados.add(Tema.campoComRotulo("E-mail", KeyEvent.VK_E, email), c);
        c.gridx = 1; c.weightx = 0.4;
        cardDados.add(Tema.campoComRotulo("Telefone", KeyEvent.VK_T, telefone), c);

        int row = 4;
        boolean isMedico = Perfil.MEDICO.equals(usuario.perfil());
        boolean isPaciente = Perfil.PACIENTE.equals(usuario.perfil());
        if (isMedico) {
            c.gridy = row++;
            c.gridx = 0; c.weightx = 0.4;
            cardDados.add(Tema.campoComRotulo("Registro profissional (CRM)", KeyEvent.VK_R, registroProfissional), c);
        }
        if (isPaciente) {
            c.gridy = row++;
            c.gridx = 0; c.weightx = 0.5;
            cardDados.add(Tema.campoComRotulo("Contato de emergência", KeyEvent.VK_C, contatoEmergencia), c);
            c.gridx = 1; c.weightx = 0.5;
            cardDados.add(Tema.campoComRotulo("Endereço residencial", KeyEvent.VK_D, endereco), c);
        }

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        botoes.setOpaque(false);
        salvar.setMnemonic(KeyEvent.VK_S);
        salvar.addActionListener(e -> salvarDados());
        alterarSenha.addActionListener(e -> {
            JFrame pai = (JFrame) SwingUtilities.getWindowAncestor(this);
            new DialogoSenha(pai, api).setVisible(true);
        });
        botoes.add(salvar);
        botoes.add(alterarSenha);
        c.gridx = 0; c.gridy = row++; c.gridwidth = 2; c.weightx = 1.0; c.insets = new Insets(14, 6, 6, 6);
        cardDados.add(botoes, c);

        status.setFont(Tema.escolherFonte(Font.BOLD, 13));
        status.setForeground(Tema.PRIMARIA_ESCURA);
        c.gridy = row; c.insets = new Insets(6, 6, 0, 6);
        cardDados.add(status, c);

        container.add(cardDados);

        if (isPaciente) {
            container.add(Box.createVerticalStrut(12));
            JPanel cardClinico = new PainelCard(new GridBagLayout(), 16, 24, Tema.PRIMARIA_CLARA, Tema.PRIMARIA);
            cardClinico.setAlignmentX(LEFT_ALIGNMENT);
            GridBagConstraints cc = new GridBagConstraints();
            cc.insets = new Insets(4, 6, 4, 6);
            cc.anchor = GridBagConstraints.NORTHWEST;

            JLabel titClin = new JLabel("Resumo Clínico (Gerenciado pela Equipe Médica)");
            titClin.setFont(Tema.escolherFonte(Font.BOLD, 15));
            titClin.setForeground(Tema.PRIMARIA_ESCURA);
            cc.gridx = 0; cc.gridy = 0; cc.gridwidth = 2; cc.weightx = 1.0; cc.fill = GridBagConstraints.HORIZONTAL;
            cardClinico.add(titClin, cc);

            cc.gridwidth = 1;
            adicionarLinhaClinica(cardClinico, cc, 1, "Tipo sanguíneo:", lblTipoSangue);
            adicionarLinhaClinica(cardClinico, cc, 2, "Alergias registradas:", lblAlergias);
            adicionarLinhaClinica(cardClinico, cc, 3, "Comorbidades:", lblComorbidades);
            container.add(cardClinico);
        }

        add(Tema.scrollLimpo(container), BorderLayout.CENTER);
        preencherCampos();
    }

    private static void adicionarLinhaClinica(JPanel p, GridBagConstraints cc, int y, String rotulo, JLabel campoValor) {
        cc.gridy = y;
        cc.gridx = 0; cc.weightx = 0; cc.fill = GridBagConstraints.NONE;
        JLabel l = new JLabel(rotulo);
        l.setFont(Tema.escolherFonte(Font.BOLD, 13));
        l.setForeground(Tema.PRIMARIA_ESCURA);
        p.add(l, cc);

        cc.gridx = 1; cc.weightx = 1.0; cc.fill = GridBagConstraints.HORIZONTAL;
        p.add(campoValor, cc);
    }

    /** Atualiza os dados clínicos exibidos buscando novamente em /me sem sobrescrever edições em andamento. */
    public void recarregarResumoClinico() {
        if (!Perfil.PACIENTE.equals(usuario.perfil())) {
            return;
        }
        Tarefas.executar(api::me, atualizado -> {
            this.usuario = atualizado;
            atualizarResumoClinicoLabels();
        }, e -> { });
    }

    private void atualizarResumoClinicoLabels() {
        lblTipoSangue.setText(nuloParaTraco(usuario.tipoSanguineo()));
        lblAlergias.setText("<html>" + nuloParaTraco(usuario.alergias()) + "</html>");
        lblComorbidades.setText("<html>" + nuloParaTraco(usuario.comorbidades()) + "</html>");
    }

    private void preencherCampos() {
        nomeExibicao.setText(valorOuVazio(usuario.nomeExibicao()));
        email.setText(valorOuVazio(usuario.email()));
        telefone.setText(valorOuVazio(usuario.telefone()));
        registroProfissional.setText(valorOuVazio(usuario.registroProfissional()));
        contatoEmergencia.setText(valorOuVazio(usuario.contatoEmergencia()));
        endereco.setText(valorOuVazio(usuario.endereco()));
        atualizarResumoClinicoLabels();
    }

    private void salvarDados() {
        String nomeValidado;
        try {
            nomeValidado = Validacao.obrigatorio("Nome completo", nomeExibicao.getText());
            String em = email.getText().trim();
            if (!em.isEmpty() && (!em.contains("@") || !em.contains("."))) {
                throw new IllegalArgumentException("O e-mail informado parece inválido. Exemplo: nome@email.com.");
            }
        } catch (IllegalArgumentException e) {
            status.setText(" ");
            Mensagens.erro(this, e.getMessage());
            return;
        }
        status.setText("Salvando alterações...");
        Tarefas.executar(() -> api.atualizarPerfil(
                nomeValidado,
                email.getText(),
                telefone.getText(),
                registroProfissional.getText(),
                contatoEmergencia.getText(),
                endereco.getText()),
                atualizado -> {
                    this.usuario = atualizado;
                    preencherCampos();
                    status.setText("<html>Dados atualizados com sucesso!</html>");
                    if (aoAtualizar != null) {
                        aoAtualizar.accept(atualizado);
                    }
                },
                e -> {
                    status.setText(" ");
                    Mensagens.erro(this, e.getMessage());
                },
                salvar);
    }

    private static String valorOuVazio(String v) {
        return v == null ? "" : v;
    }

    private static String nuloParaTraco(String v) {
        return (v == null || v.isBlank()) ? "Não informado" : v;
    }
}
