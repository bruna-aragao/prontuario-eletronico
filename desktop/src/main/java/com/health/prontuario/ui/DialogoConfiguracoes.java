package com.health.prontuario.ui;

import com.health.prontuario.files.ArquivoConfiguracoes;
import com.health.prontuario.files.Configuracoes;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

/** Tela de configurações: edita e grava o config.bin. */
public class DialogoConfiguracoes extends JDialog {

    public DialogoConfiguracoes(Window pai, ArquivoConfiguracoes arquivo, Configuracoes atual,
                                Consumer<Configuracoes> aoSalvar) {
        super(pai, "Configurações", ModalityType.APPLICATION_MODAL);

        JTextField endereco = new JTextField(atual.enderecoApi(), 26);
        Tema.estilizarCampos(endereco);
        JSpinner intervalo = new JSpinner(new SpinnerNumberModel(atual.intervaloAlertasSeg(),
                Configuracoes.INTERVALO_MIN, Configuracoes.INTERVALO_MAX, 1));

        JPanel card = new PainelCard(new GridBagLayout(), 18, 22);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.WEST;

        JLabel l1 = new JLabel("Atualizar alertas a cada (segundos)");
        l1.setFont(Tema.escolherFonte(Font.BOLD, 13));
        l1.setLabelFor(intervalo);
        l1.setDisplayedMnemonic(KeyEvent.VK_A);
        JLabel l2 = new JLabel("Endereço padrão da API");
        l2.setFont(Tema.escolherFonte(Font.BOLD, 13));
        l2.setLabelFor(endereco);
        l2.setDisplayedMnemonic(KeyEvent.VK_E);
        c.gridx = 0; c.gridy = 0; card.add(l1, c);
        c.gridx = 1; card.add(intervalo, c);
        c.gridx = 0; c.gridy = 1; card.add(l2, c);
        c.gridx = 1; card.add(endereco, c);

        JLabel onde = new JLabel("<html>Arquivo: " + arquivo.getArquivo().getPath()
                + "<br>O novo endereço vale a partir do próximo login.</html>");
        onde.setForeground(Tema.TEXTO_SUAVE);
        onde.setFont(Tema.escolherFonte(Font.PLAIN, 12));
        c.gridx = 0; c.gridy = 2; c.gridwidth = 2; card.add(onde, c);

        JButton salvar = new BotaoPrimario("Salvar");
        salvar.setMnemonic(KeyEvent.VK_S);
        JButton cancelar = new BotaoSecundario("Cancelar");
        cancelar.setMnemonic(KeyEvent.VK_C);
        cancelar.addActionListener(e -> dispose());
        salvar.addActionListener(e -> {
            Configuracoes nova;
            try {
                nova = atual.comEndereco(endereco.getText()).comIntervalo((Integer) intervalo.getValue());
            } catch (IllegalArgumentException ex) {
                Mensagens.erro(this, ex.getMessage());
                return;
            }
            try {
                arquivo.salvar(nova);
            } catch (IOException ex) {
                Mensagens.erro(this, "Não foi possível salvar as configurações: " + ex.getMessage());
                return;
            }
            aoSalvar.accept(nova);
            dispose();
        });
        JPanel botoes = new JPanel();
        botoes.setOpaque(false);
        botoes.add(salvar);
        botoes.add(cancelar);
        c.gridy = 3; c.anchor = GridBagConstraints.EAST; card.add(botoes, c);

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
}
