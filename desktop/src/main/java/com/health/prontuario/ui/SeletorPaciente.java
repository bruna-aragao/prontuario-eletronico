package com.health.prontuario.ui;

import com.health.prontuario.client.ApiClient;
import com.health.prontuario.client.PacienteDto;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import java.util.Locale;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Linha responsiva "Paciente: [lista flexível] [Busca rápida] [Recarregar]" usada no topo das abas.
 */
public class SeletorPaciente extends JPanel {

    private final JButton atualizar = new BotaoSecundario("Recarregar");

    public SeletorPaciente(ApiClient api, ModeloPacientes modelo) {
        super(new GridBagLayout());
        setOpaque(false);

        JComboBox<PacienteDto> combo = new JComboBox<>(modelo);
        combo.setBackground(Tema.CARD);
        combo.setPrototypeDisplayValue(new PacienteDto(9999, "Nome do paciente", null));
        combo.setMinimumSize(new Dimension(170, 32));
        combo.getAccessibleContext().setAccessibleName("Paciente");

        JTextField busca = new JTextField(12);
        Tema.estilizarCampos(busca);
        Tema.placeholder(busca, "Buscar por nome...");
        busca.setToolTipText("Digite parte do nome para selecionar rapidamente");
        busca.getDocument().addDocumentListener(new DocumentListener() {
            private void localizar() {
                String termo = busca.getText().trim().toLowerCase(Locale.ROOT);
                if (termo.isEmpty()) {
                    return;
                }
                for (int i = 0; i < modelo.getSize(); i++) {
                    PacienteDto p = modelo.getElementAt(i);
                    if (p != null && p.nome().toLowerCase(Locale.ROOT).contains(termo)) {
                        modelo.setSelectedItem(p);
                        return;
                    }
                }
            }
            @Override public void insertUpdate(DocumentEvent e) { localizar(); }
            @Override public void removeUpdate(DocumentEvent e) { localizar(); }
            @Override public void changedUpdate(DocumentEvent e) { localizar(); }
        });

        JLabel rotulo = new JLabel("Paciente:");
        rotulo.setFont(Tema.escolherFonte(Font.BOLD, 13));
        rotulo.setForeground(Tema.TEXTO);
        rotulo.setLabelFor(combo);
        rotulo.setDisplayedMnemonic(KeyEvent.VK_P);

        atualizar.setMnemonic(KeyEvent.VK_U);
        atualizar.setToolTipText("Recarregar a lista de pacientes cadastrados");
        atualizar.addActionListener(e -> recarregar(api, modelo, this));

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(2, 0, 2, 8);
        c.gridy = 0;
        c.gridx = 0; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        add(rotulo, c);

        c.gridx = 1; c.weightx = 1.0; c.fill = GridBagConstraints.HORIZONTAL;
        add(combo, c);

        c.gridx = 2; c.weightx = 0.25; c.fill = GridBagConstraints.HORIZONTAL;
        add(busca, c);

        c.gridx = 3; c.weightx = 0; c.fill = GridBagConstraints.NONE; c.insets = new Insets(2, 0, 2, 0);
        add(atualizar, c);
    }

    /** Busca a lista na API e atualiza o modelo compartilhado. */
    public static void recarregar(ApiClient api, ModeloPacientes modelo, java.awt.Component pai) {
        Tarefas.executar(api::listarPacientes, modelo::definir,
                e -> Mensagens.erro(pai, e.getMessage()));
    }
}
