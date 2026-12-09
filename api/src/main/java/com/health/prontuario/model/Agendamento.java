package com.health.prontuario.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDateTime;

/** Consulta ou exame marcado para um paciente (horário local da clínica, sem fuso). */
@Entity
@Table(name = "agendamentos")
public class Agendamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paciente_id")
    private Paciente paciente;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoAgendamento tipo;

    /** Especialidade da consulta ou nome do exame. */
    @Column(nullable = false, length = 100)
    private String descricao;

    /** Login do médico responsável pela consulta (permite separar filas por profissional). */
    @Column(length = 30)
    private String medicoLogin;

    /** Especialidade clínica vinculada ao agendamento para filtros na recepção. */
    @Column(length = 80)
    private String especialidade;

    @Column(nullable = false)
    private LocalDateTime dataHora;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusAgendamento status = StatusAgendamento.AGENDADO;

    @Column(nullable = false)
    private String criadoPor;

    @Column(nullable = false)
    private Instant criadoEm = Instant.now();

    protected Agendamento() { }

    public Agendamento(Paciente paciente, TipoAgendamento tipo, String descricao,
                       LocalDateTime dataHora, String criadoPor) {
        this(paciente, tipo, descricao, dataHora, criadoPor, null, null);
    }

    public Agendamento(Paciente paciente, TipoAgendamento tipo, String descricao,
                       LocalDateTime dataHora, String criadoPor,
                       String medicoLogin, String especialidade) {
        if (paciente == null || tipo == null || dataHora == null) {
            throw new IllegalArgumentException("Paciente, tipo e data/hora são obrigatórios");
        }
        if (descricao == null || descricao.isBlank()) {
            throw new IllegalArgumentException("Informe a descrição (especialidade ou nome do exame)");
        }
        if (descricao.trim().length() > 100) {
            throw new IllegalArgumentException("A descrição deve ter no máximo 100 caracteres");
        }
        this.paciente = paciente;
        this.tipo = tipo;
        this.descricao = descricao.trim();
        this.dataHora = dataHora;
        this.criadoPor = criadoPor;
        this.medicoLogin = (medicoLogin == null || medicoLogin.isBlank()) ? null : Usuario.normalizar(medicoLogin);
        this.especialidade = (especialidade == null || especialidade.isBlank()) ? null : especialidade.trim();
    }

    public void cancelar() {
        if (status == StatusAgendamento.CANCELADO) {
            throw new IllegalArgumentException("Este agendamento já está cancelado.");
        }
        if (status == StatusAgendamento.CONCLUIDO) {
            throw new IllegalArgumentException("Este agendamento já foi concluído e não pode ser cancelado.");
        }
        this.status = StatusAgendamento.CANCELADO;
    }

    public void concluir() {
        if (status == StatusAgendamento.CANCELADO) {
            throw new IllegalArgumentException("Este agendamento está cancelado e não pode ser concluído.");
        }
        if (status == StatusAgendamento.CONCLUIDO) {
            throw new IllegalArgumentException("Este agendamento já foi concluído.");
        }
        this.status = StatusAgendamento.CONCLUIDO;
    }

    public Long getId() { return id; }
    public Paciente getPaciente() { return paciente; }
    public TipoAgendamento getTipo() { return tipo; }
    public String getDescricao() { return descricao; }
    public String getMedicoLogin() { return medicoLogin; }
    public String getEspecialidade() { return especialidade; }
    public LocalDateTime getDataHora() { return dataHora; }
    public StatusAgendamento getStatus() { return status; }
    public String getCriadoPor() { return criadoPor; }
}
