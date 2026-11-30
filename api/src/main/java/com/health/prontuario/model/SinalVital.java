package com.health.prontuario.model;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * Leitura simulada de sinais vitais.
 * Unidades: frequência cardíaca em bpm; saturação de O2 em %; temperatura em °C.
 */
@Entity
public class SinalVital {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paciente_id")
    private Paciente paciente;

    private Integer frequenciaCardiaca;
    private Integer saturacaoO2;
    private Double temperaturaC;

    @Column(nullable = false)
    private Instant medidoEm;

    @Column(nullable = false)
    private String registradoPor;

    protected SinalVital() { }

    public SinalVital(Paciente paciente, Integer frequenciaCardiaca, Integer saturacaoO2,
                      Double temperaturaC, Instant medidoEm, String registradoPor) {
        this.paciente = paciente;
        this.frequenciaCardiaca = frequenciaCardiaca;
        this.saturacaoO2 = saturacaoO2;
        this.temperaturaC = temperaturaC;
        this.medidoEm = medidoEm;
        this.registradoPor = registradoPor;
    }

    public Long getId() { return id; }
    public Paciente getPaciente() { return paciente; }
    public Integer getFrequenciaCardiaca() { return frequenciaCardiaca; }
    public Integer getSaturacaoO2() { return saturacaoO2; }
    public Double getTemperaturaC() { return temperaturaC; }
    public Instant getMedidoEm() { return medidoEm; }
    public String getRegistradoPor() { return registradoPor; }
}
