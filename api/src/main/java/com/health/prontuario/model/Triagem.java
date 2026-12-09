package com.health.prontuario.model;

import jakarta.persistence.*;
import java.time.Instant;

/** Registro de pré-triagem e fila de chamada por médico/consultório. */
@Entity
@Table(name = "triagens")
public class Triagem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paciente_id")
    private Paciente paciente;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PrioridadeManchester prioridade = PrioridadeManchester.VERDE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private StatusTriagem status = StatusTriagem.AGUARDANDO;

    @Column(nullable = false, length = 600)
    private String sintomas;

    @Column(length = 400)
    private String observacoes;

    @Column(length = 30)
    private String medicoDestino;

    @Column(length = 60)
    private String salaConsultorio;

    @Column(length = 20)
    private String pressaoReferencia;

    private Double temperaturaReferencia;
    private Integer saturacaoReferencia;
    private Integer dorEscala;

    @Column(nullable = false, length = 30)
    private String registradoPor;

    @Column(nullable = false)
    private Instant criadoEm = Instant.now();

    private Instant chamadoEm;

    @Column(nullable = false)
    private int quantidadeChamadas = 0;

    protected Triagem() { }

    public Triagem(Paciente paciente,
                   PrioridadeManchester prioridade,
                   String sintomas,
                   String observacoes,
                   String medicoDestino,
                   String salaConsultorio,
                   String pressaoReferencia,
                   Double temperaturaReferencia,
                   Integer saturacaoReferencia,
                   Integer dorEscala,
                   String registradoPor) {
        if (paciente == null) {
            throw new IllegalArgumentException("Paciente é obrigatório na pré-triagem.");
        }
        if (sintomas == null || sintomas.isBlank()) {
            throw new IllegalArgumentException("Informe os sintomas principais do paciente.");
        }
        this.paciente = paciente;
        this.prioridade = prioridade != null ? prioridade : PrioridadeManchester.VERDE;
        this.sintomas = sintomas.trim();
        this.observacoes = limpar(observacoes);
        this.medicoDestino = (medicoDestino == null || medicoDestino.isBlank())
                ? null : Usuario.normalizar(medicoDestino);
        this.salaConsultorio = limpar(salaConsultorio);
        this.pressaoReferencia = limpar(pressaoReferencia);
        this.temperaturaReferencia = temperaturaReferencia;
        this.saturacaoReferencia = saturacaoReferencia;
        this.dorEscala = dorEscala;
        this.registradoPor = (registradoPor == null || registradoPor.isBlank())
                ? "recepcao" : Usuario.normalizar(registradoPor);
    }

    public void chamar(String salaOverride) {
        if (this.status == StatusTriagem.CANCELADO || this.status == StatusTriagem.FINALIZADO) {
            throw new IllegalArgumentException("Este atendimento já foi encerrado e não pode ser chamado.");
        }
        if (salaOverride != null && !salaOverride.isBlank()) {
            this.salaConsultorio = salaOverride.trim();
        }
        this.status = StatusTriagem.CHAMADO;
        this.chamadoEm = Instant.now();
        this.quantidadeChamadas += 1;
    }

    public void alterarStatus(StatusTriagem novoStatus) {
        if (novoStatus == null) {
            throw new IllegalArgumentException("Informe o novo status da triagem.");
        }
        this.status = novoStatus;
        if (novoStatus == StatusTriagem.CHAMADO) {
            this.chamadoEm = Instant.now();
            this.quantidadeChamadas += 1;
        }
    }

    private static String limpar(String v) {
        return (v == null || v.isBlank()) ? null : v.trim();
    }

    public Long getId() { return id; }
    public Paciente getPaciente() { return paciente; }
    public PrioridadeManchester getPrioridade() { return prioridade; }
    public StatusTriagem getStatus() { return status; }
    public String getSintomas() { return sintomas; }
    public String getObservacoes() { return observacoes; }
    public String getMedicoDestino() { return medicoDestino; }
    public String getSalaConsultorio() { return salaConsultorio; }
    public String getPressaoReferencia() { return pressaoReferencia; }
    public Double getTemperaturaReferencia() { return temperaturaReferencia; }
    public Integer getSaturacaoReferencia() { return saturacaoReferencia; }
    public Integer getDorEscala() { return dorEscala; }
    public String getRegistradoPor() { return registradoPor; }
    public Instant getCriadoEm() { return criadoEm; }
    public Instant getChamadoEm() { return chamadoEm; }
    public int getQuantidadeChamadas() { return quantidadeChamadas; }
}
