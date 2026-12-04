package com.health.prontuario.model;

import jakarta.persistence.*;
import java.time.Instant;

/** Registro do prontuário. Subclasses: Exame, Receita e Atendimento. */
@Entity
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class RegistroClinico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paciente_id")
    private Paciente paciente;

    @Column(nullable = false)
    private String responsavel;

    @Column(nullable = false)
    private Instant criadoEm = Instant.now();

    /** Nota clínica cifrada com AES/GCM (Base64). Nunca fica legível no banco. */
    @Column(length = 4000)
    private String notaCifrada;

    protected RegistroClinico() { }

    protected RegistroClinico(Paciente paciente, String responsavel, String notaCifrada) {
        this.paciente = paciente;
        this.responsavel = responsavel;
        this.notaCifrada = notaCifrada;
    }

    public abstract TipoRegistro getTipo();
    public abstract String getTitulo();
    public abstract String getDetalhe();

    public String getUnidade() { return null; }

    /** Só exames têm anexo; os demais tipos devolvem null. */
    public String getAnexoNome() { return null; }
    public Long getAnexoTamanho() { return null; }

    /** Polimorfismo: define o que o perfil PACIENTE enxerga no histórico. */
    public boolean isVisivelAoPaciente() { return false; }

    public Long getId() { return id; }
    public Paciente getPaciente() { return paciente; }
    public String getResponsavel() { return responsavel; }
    public Instant getCriadoEm() { return criadoEm; }
    public String getNotaCifrada() { return notaCifrada; }
}
