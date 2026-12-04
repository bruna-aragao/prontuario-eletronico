package com.health.prontuario.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
public class Paciente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false)
    private LocalDate dataNascimento;

    /** Login do paciente no sistema (opcional; liga o perfil PACIENTE ao seu prontuário). */
    @Column(unique = true)
    private String usuario;

    @Column(length = 120)
    private String email;

    @Column(length = 30)
    private String telefone;

    @Column(length = 10)
    private String tipoSanguineo;

    @Column(length = 500)
    private String alergias;

    @Column(length = 500)
    private String comorbidades;

    @Column(length = 150)
    private String contatoEmergencia;

    @Column(length = 250)
    private String endereco;

    protected Paciente() { }

    public Paciente(String nome, LocalDate dataNascimento, String usuario) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Nome é obrigatório");
        }
        if (dataNascimento == null || dataNascimento.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Data de nascimento inválida");
        }
        this.nome = nome.trim();
        this.dataNascimento = dataNascimento;
        this.usuario = (usuario == null || usuario.isBlank()) ? null : usuario.trim();
    }

    /** Liga o prontuário ao login de uma conta PACIENTE. */
    public void vincularUsuario(String login) {
        if (login == null || login.isBlank()) {
            throw new IllegalArgumentException("Login inválido");
        }
        this.usuario = login.trim();
    }

    public void atualizarDadosPessoais(String nome, String email, String telefone,
                                       String contatoEmergencia, String endereco) {
        if (nome != null && !nome.isBlank()) {
            this.nome = nome.trim();
        }
        this.email = limpar(email);
        this.telefone = limpar(telefone);
        this.contatoEmergencia = limpar(contatoEmergencia);
        this.endereco = limpar(endereco);
    }

    public void atualizarDadosClinicos(String tipoSanguineo, String alergias, String comorbidades) {
        this.tipoSanguineo = limpar(tipoSanguineo);
        this.alergias = limpar(alergias);
        this.comorbidades = limpar(comorbidades);
    }

    private static String limpar(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.trim();
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public LocalDate getDataNascimento() { return dataNascimento; }
    public String getUsuario() { return usuario; }
    public String getEmail() { return email; }
    public String getTelefone() { return telefone; }
    public String getTipoSanguineo() { return tipoSanguineo; }
    public String getAlergias() { return alergias; }
    public String getComorbidades() { return comorbidades; }
    public String getContatoEmergencia() { return contatoEmergencia; }
    public String getEndereco() { return endereco; }

    @Override
    public String toString() { return "Paciente{id=" + id + ", nome=" + nome + "}"; }
}
