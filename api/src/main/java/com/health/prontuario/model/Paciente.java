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

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public LocalDate getDataNascimento() { return dataNascimento; }
    public String getUsuario() { return usuario; }

    @Override
    public String toString() { return "Paciente{id=" + id + ", nome=" + nome + "}"; }
}
