package com.health.prontuario.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "triagens")
public class Triagem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "paciente_id", nullable = false)
    private Paciente paciente;

    @Column(nullable = false, columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP")
    private LocalDateTime dataCriacao;

    @Column(columnDefinition = "LONGTEXT")
    private String sintomas;

    @Column(columnDefinition = "LONGTEXT")
    private String historicoMedicacoes;

    @Column(length = 255)
    private String alergias;

    @Column(length = 255)
    private String medicamentosEmUso;

    @Column(length = 100)
    private String pressaoArterial;

    @Column(length = 100)
    private String frequenciaCardiaca;

    @Column
    private Double temperatura;

    @Column
    private Double peso;

    @Column
    private Double altura;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Prioridade prioridade;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusTriagem status;

    @Column(nullable = false)
    private Boolean chamadaRealizada = false;

    @ManyToOne
    @JoinColumn(name = "criada_por")
    private Usuario criadaPor;

    protected Triagem() { }

    public Triagem(Paciente paciente, String sintomas, Prioridade prioridade, Usuario criadaPor) {
        if (paciente == null) {
            throw new IllegalArgumentException("Paciente é obrigatório");
        }
        if (prioridade == null) {
            throw new IllegalArgumentException("Prioridade é obrigatória");
        }
        this.paciente = paciente;
        this.sintomas = (sintomas == null || sintomas.isBlank()) ? null : sintomas.trim();
        this.prioridade = prioridade;
        this.status = StatusTriagem.AGUARDANDO;
        this.dataCriacao = LocalDateTime.now();
        this.criadaPor = criadaPor;
        this.chamadaRealizada = false;
    }

    public void atualizarDados(String sintomas, String historico, String alergias, String medicamentos) {
        this.sintomas = limpar(sintomas);
        this.historicoMedicacoes = limpar(historico);
        this.alergias = limpar(alergias);
        this.medicamentosEmUso = limpar(medicamentos);
    }

    public void atualizarSinaisVitais(String pressao, String frequencia, Double temp, Double peso, Double altura) {
        this.pressaoArterial = limpar(pressao);
        this.frequenciaCardiaca = limpar(frequencia);
        this.temperatura = temp;
        this.peso = peso;
        this.altura = altura;
    }

    public void atualizarStatus(StatusTriagem novoStatus) {
        if (novoStatus != null) {
            this.status = novoStatus;
        }
    }

    public void atualizarPrioridade(Prioridade novaPrioridade) {
        if (novaPrioridade != null) {
            this.prioridade = novaPrioridade;
        }
    }

    public void marcarChamada() {
        this.chamadaRealizada = true;
    }

    private static String limpar(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.trim();
    }

    public Long getId() { return id; }
    public Paciente getPaciente() { return paciente; }
    public LocalDateTime getDataCriacao() { return dataCriacao; }
    public String getSintomas() { return sintomas; }
    public String getHistoricoMedicacoes() { return historicoMedicacoes; }
    public String getAlergias() { return alergias; }
    public String getMedicamentosEmUso() { return medicamentosEmUso; }
    public String getPressaoArterial() { return pressaoArterial; }
    public String getFrequenciaCardiaca() { return frequenciaCardiaca; }
    public Double getTemperatura() { return temperatura; }
    public Double getPeso() { return peso; }
    public Double getAltura() { return altura; }
    public Prioridade getPrioridade() { return prioridade; }
    public StatusTriagem getStatus() { return status; }
    public Boolean getChamadaRealizada() { return chamadaRealizada; }
    public Usuario getCriadaPor() { return criadaPor; }

    @Override
    public String toString() {
        return "Triagem{id=" + id + ", paciente=" + paciente.getNome() + ", status=" + status + "}";
    }

    public enum Prioridade {
        BAIXA, MEDIA, ALTA, CRITICA
    }

    public enum StatusTriagem {
        AGUARDANDO, TRIADA, VISTO_MEDICO, CONCLUIDO
    }
}
