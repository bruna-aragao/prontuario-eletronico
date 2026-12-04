package com.health.prontuario.ui;

import com.health.prontuario.client.ApiClient;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.FlowLayout;
import java.awt.event.KeyEvent;

/** Linha "Paciente: [lista] [Atualizar lista]" usada no topo de várias abas. */
public class SeletorPaciente extends JPanel {

    private final ApiClient api;
    private final ModeloPacientes modelo;
    private final JButton atualizar = new JButton("Atualizar lista");

    public SeletorPaciente(ApiClient api, ModeloPacientes modelo) {
        super(new FlowLayout(FlowLayout.LEFT, 8, 4));
        this.api = api;
        this.modelo = modelo;

        JComboBox<com.health.prontuario.client.PacienteDto> combo = new JComboBox<>(modelo);
        combo.setPrototypeDisplayValue(new com.health.prontuario.client.PacienteDto(
                9999, "Nome de paciente bem comprido para caber", null));
        combo.getAccessibleContext().setAccessibleName("Paciente");
        JLabel rotulo = new JLabel("Paciente:");
        rotulo.setLabelFor(combo);
        rotulo.setDisplayedMnemonic(KeyEvent.VK_P);
        atualizar.setMnemonic(KeyEvent.VK_U);
        atualizar.addActionListener(e -> recarregar(api, modelo, this));

        add(rotulo);
        add(combo);
        add(atualizar);
    }

    /** Busca a lista na API e atualiza o modelo compartilhado. */
    public static void recarregar(ApiClient api, ModeloPacientes modelo, java.awt.Component pai) {
        Tarefas.executar(api::listarPacientes, modelo::definir,
                e -> Mensagens.erro(pai, e.getMessage()));
    }
}
