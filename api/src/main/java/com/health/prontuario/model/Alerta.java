package com.health.prontuario.model;

import jakarta.persistence.*;
import java.time.Instant;

/** Alerta de triagem SIMULADA. Não é diagnóstico nem prescrição. */
@Entity
public class Alerta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paciente_id")
    private Paciente paciente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sinal_id")
    private SinalVital sinal;

    @Column(nullable = false)
    private String regra;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Severidade severidade;

    @Column(nullable = false, length = 500)
    private String justificativa;

    @Column(nullable = false)
    private Instant criadoEm = Instant.now();

    protected Alerta() { }

    public Alerta(Paciente paciente, SinalVital sinal, String regra,
                  Severidade severidade, String justificativa) {
        this.paciente = paciente;
        this.sinal = sinal;
        this.regra = regra;
        this.severidade = severidade;
        this.justificativa = justificativa;
    }

    public Long getId() { return id; }
    public Paciente getPaciente() { return paciente; }
    public SinalVital getSinal() { return sinal; }
    public String getRegra() { return regra; }
    public Severidade getSeveridade() { return severidade; }
    public String getJustificativa() { return justificativa; }
    public Instant getCriadoEm() { return criadoEm; }
}
