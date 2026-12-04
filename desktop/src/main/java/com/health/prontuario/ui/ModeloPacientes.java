package com.health.prontuario.ui;

import com.health.prontuario.client.PacienteDto;
import java.util.List;
import javax.swing.DefaultComboBoxModel;

/**
 * Lista de pacientes compartilhada pelas abas: ao escolher um paciente em uma aba,
 * ele continua selecionado nas outras.
 */
public class ModeloPacientes extends DefaultComboBoxModel<PacienteDto> {

    /** Troca a lista mantendo a seleção atual, se o paciente ainda existir. */
    public void definir(List<PacienteDto> lista) {
        PacienteDto anterior = selecionado();
        removeAllElements();
        for (PacienteDto p : lista) {
            addElement(p);
        }
        if (anterior != null) {
            selecionarPorId(anterior.id());
        }
    }

    public void selecionarPorId(long id) {
        for (int i = 0; i < getSize(); i++) {
            if (getElementAt(i).id() == id) {
                setSelectedItem(getElementAt(i));
                return;
            }
        }
    }

    public PacienteDto selecionado() {
        return (PacienteDto) getSelectedItem();
    }
}
