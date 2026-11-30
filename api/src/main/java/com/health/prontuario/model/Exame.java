package com.health.prontuario.model;

import jakarta.persistence.Entity;

@Entity
public class Exame extends RegistroClinico {

    private String nome;
    private String resultado;
    private String unidade;

    protected Exame() { }

    public Exame(Paciente paciente, String responsavel, String notaCifrada,
                 String nome, String resultado, String unidade) {
        super(paciente, responsavel, notaCifrada);
        this.nome = nome;
        this.resultado = resultado;
        this.unidade = unidade;
    }

    @Override public TipoRegistro getTipo() { return TipoRegistro.EXAME; }
    @Override public String getTitulo() { return nome; }
    @Override public String getDetalhe() { return resultado; }
    @Override public String getUnidade() { return unidade; }
    @Override public boolean isVisivelAoPaciente() { return true; }
}
