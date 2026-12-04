package com.health.prontuario.model;

import jakarta.persistence.Entity;

/** Registro de receita feita pelo médico. Visível ao paciente no seu portal (sem nota clínica). */
@Entity
public class Receita extends RegistroClinico {

    private String medicamento;
    private String posologia;

    protected Receita() { }

    public Receita(Paciente paciente, String responsavel, String notaCifrada,
                   String medicamento, String posologia) {
        super(paciente, responsavel, notaCifrada);
        this.medicamento = medicamento;
        this.posologia = posologia;
    }

    @Override public TipoRegistro getTipo() { return TipoRegistro.RECEITA; }
    @Override public String getTitulo() { return medicamento; }
    @Override public String getDetalhe() { return posologia; }
    @Override public boolean isVisivelAoPaciente() { return true; }
}
