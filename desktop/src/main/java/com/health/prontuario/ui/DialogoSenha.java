package com.health.prontuario.ui;

import com.health.prontuario.client.ApiClient;
import com.health.prontuario.util.Validacao;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;

/** Troca a senha de quem está logado (Sessão > Alterar senha). */
public class DialogoSenha extends JDialog {

    private final ApiClient api;
    private final JPasswordField atual = new JPasswordField(16);
    private final JPasswordField nova = new JPasswordField(16);
    private final JPasswordField confirma = new JPasswordField(16);
    private final JLabel mensagem = new JLabel(" ");
    private final JButton salvar = new BotaoPrimario("Salvar");

    public DialogoSenha(Frame pai, ApiClient api) {
        super(pai, "Alterar senha", true);
        this.api = api;
        Tema.estilizarCampos(atual, nova, confirma);
        JPanel card = new PainelCard(new GridBagLayout(), 18, 22);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.WEST;
        linha(card, c, 0, "Senha atual", KeyEvent.VK_A, atual);
        linha(card, c, 1, "Nova senha (6 a 72 caracteres)", KeyEvent.VK_N, nova);
        linha(card, c, 2, "Repita a nova senha", KeyEvent.VK_R, confirma);
        mensagem.setForeground(Tema.ERRO);
        c.gridx = 0; c.gridy = 3; c.gridwidth = 2;
        card.add(mensagem, c);

        JButton cancelar = new BotaoSecundario("Cancelar");
        cancelar.addActionListener(e -> dispose());
        salvar.setMnemonic(KeyEvent.VK_S);
        salvar.addActionListener(e -> salvar());
        JPanel botoes = new JPanel();
        botoes.setOpaque(false);
        botoes.add(salvar);
        botoes.add(cancelar);
        c.gridy = 4; c.anchor = GridBagConstraints.EAST;
        card.add(botoes, c);

        JPanel raiz = new JPanel(new BorderLayout());
        raiz.setBackground(Tema.FUNDO);
        raiz.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        raiz.add(card, BorderLayout.CENTER);
        setContentPane(raiz);
        getRootPane().setDefaultButton(salvar);
        pack();
        setResizable(false);
        setLocationRelativeTo(pai);
    }

    private void linha(JPanel p, GridBagConstraints c, int y, String rotulo, int tecla, JPasswordField campo) {
        JLabel l = new JLabel(rotulo);
        l.setFont(Tema.escolherFonte(Font.BOLD, 13));
        l.setLabelFor(campo);
        l.setDisplayedMnemonic(tecla);
        c.gridx = 0; c.gridy = y; c.gridwidth = 1;
        p.add(l, c);
        c.gridx = 1;
        p.add(campo, c);
    }

    private void salvar() {
        String a = new String(atual.getPassword());
        String n;
        try {
            if (a.isEmpty()) {
                throw new IllegalArgumentException("Informe a senha atual.");
            }
            n = Validacao.senhaNova(new String(nova.getPassword()), new String(confirma.getPassword()));
        } catch (IllegalArgumentException e) {
            mensagem.setText("<html>" + e.getMessage() + "</html>");
            return;
        }
        mensagem.setText("Salvando...");
        Tarefas.executar(() -> { api.alterarSenha(a, n); return Boolean.TRUE; }, ok -> {
            dispose();
            Mensagens.info(getOwner(), "Senha alterada. Use a nova senha no próximo login.");
        }, e -> {
            mensagem.setText("<html>" + e.getMessage().replace("\n", "<br>") + "</html>");
            atual.setText("");
            atual.requestFocusInWindow();
        }, salvar);
    }
}
