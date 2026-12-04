package com.health.prontuario.model;

import jakarta.persistence.Entity;

@Entity
public class Exame extends RegistroClinico {

    private String nome;
    private String resultado;
    private String unidade;

    /** Metadados do arquivo do exame (o conteúdo cifrado fica em AnexoExame). */
    private String anexoNome;
    private String anexoTipo;
    private Long anexoTamanho;

    protected Exame() { }

    public Exame(Paciente paciente, String responsavel, String notaCifrada,
                 String nome, String resultado, String unidade) {
        super(paciente, responsavel, notaCifrada);
        this.nome = nome;
        this.resultado = resultado;
        this.unidade = unidade;
    }

    public void registrarAnexo(String nome, String tipo, long tamanho) {
        this.anexoNome = nome;
        this.anexoTipo = tipo;
        this.anexoTamanho = tamanho;
    }

    public String getAnexoTipo() { return anexoTipo; }
    @Override public String getAnexoNome() { return anexoNome; }
    @Override public Long getAnexoTamanho() { return anexoTamanho; }

    @Override public TipoRegistro getTipo() { return TipoRegistro.EXAME; }
    @Override public String getTitulo() { return nome; }
    @Override public String getDetalhe() { return resultado; }
    @Override public String getUnidade() { return unidade; }
    @Override public boolean isVisivelAoPaciente() { return true; }
}
