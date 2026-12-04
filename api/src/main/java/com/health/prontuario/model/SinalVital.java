package com.health.prontuario.model;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * Leitura de sinais vitais e antropometria.
 * Unidades: FC em bpm; SpO2 em %; temperatura em °C; pressão arterial em mmHg; peso em kg; altura em cm.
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
    private Integer pressaoSistolica;
    private Integer pressaoDiastolica;
    private Double pesoKg;
    private Double alturaCm;

    @Column(nullable = false)
    private Instant medidoEm;

    @Column(nullable = false)
    private String registradoPor;

    protected SinalVital() { }

    public SinalVital(Paciente paciente, Integer frequenciaCardiaca, Integer saturacaoO2,
                      Double temperaturaC, Instant medidoEm, String registradoPor) {
        this(paciente, frequenciaCardiaca, saturacaoO2, temperaturaC, null, null, null, null, medidoEm, registradoPor);
    }

    public SinalVital(Paciente paciente, Integer frequenciaCardiaca, Integer saturacaoO2,
                      Double temperaturaC, Integer pressaoSistolica, Integer pressaoDiastolica,
                      Double pesoKg, Double alturaCm, Instant medidoEm, String registradoPor) {
        this.paciente = paciente;
        this.frequenciaCardiaca = frequenciaCardiaca;
        this.saturacaoO2 = saturacaoO2;
        this.temperaturaC = temperaturaC;
        this.pressaoSistolica = pressaoSistolica;
        this.pressaoDiastolica = pressaoDiastolica;
        this.pesoKg = pesoKg;
        this.alturaCm = alturaCm;
        this.medidoEm = medidoEm;
        this.registradoPor = registradoPor;
    }

    public Long getId() { return id; }
    public Paciente getPaciente() { return paciente; }
    public Integer getFrequenciaCardiaca() { return frequenciaCardiaca; }
    public Integer getSaturacaoO2() { return saturacaoO2; }
    public Double getTemperaturaC() { return temperaturaC; }
    public Integer getPressaoSistolica() { return pressaoSistolica; }
    public Integer getPressaoDiastolica() { return pressaoDiastolica; }
    public Double getPesoKg() { return pesoKg; }
    public Double getAlturaCm() { return alturaCm; }
    public Instant getMedidoEm() { return medidoEm; }
    public String getRegistradoPor() { return registradoPor; }
}
