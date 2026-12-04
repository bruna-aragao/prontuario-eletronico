package com.health.prontuario.ui;

import com.health.prontuario.client.ApiClient;
import com.health.prontuario.util.Validacao;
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
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.WEST;
        linha(p, c, 0, "Senha atual", KeyEvent.VK_A, atual);
        linha(p, c, 1, "Nova senha (6 a 72 caracteres)", KeyEvent.VK_N, nova);
        linha(p, c, 2, "Repita a nova senha", KeyEvent.VK_R, confirma);
        mensagem.setForeground(Tema.ERRO);
        c.gridx = 0; c.gridy = 3; c.gridwidth = 2;
        p.add(mensagem, c);

        JButton cancelar = new JButton("Cancelar");
        cancelar.addActionListener(e -> dispose());
        salvar.setMnemonic(KeyEvent.VK_S);
        salvar.addActionListener(e -> salvar());
        JPanel botoes = new JPanel();
        botoes.add(salvar);
        botoes.add(cancelar);
        c.gridy = 4;
        p.add(botoes, c);

        setContentPane(p);
        getRootPane().setDefaultButton(salvar);
        pack();
        setLocationRelativeTo(pai);
    }

    private void linha(JPanel p, GridBagConstraints c, int y, String rotulo, int tecla, JPasswordField campo) {
        JLabel l = new JLabel(rotulo);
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
