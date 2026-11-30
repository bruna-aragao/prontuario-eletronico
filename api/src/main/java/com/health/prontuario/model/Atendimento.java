package com.health.prontuario.model;

import jakarta.persistence.Entity;

/** Consulta/atendimento realizado. */
@Entity
public class Atendimento extends RegistroClinico {

    private String motivo;
    private String resumo;

    protected Atendimento() { }

    public Atendimento(Paciente paciente, String responsavel, String notaCifrada,
                       String motivo, String resumo) {
        super(paciente, responsavel, notaCifrada);
        this.motivo = motivo;
        this.resumo = resumo;
    }

    @Override public TipoRegistro getTipo() { return TipoRegistro.ATENDIMENTO; }
    @Override public String getTitulo() { return motivo; }
    @Override public String getDetalhe() { return resumo; }
    @Override public boolean isVisivelAoPaciente() { return true; }
}
