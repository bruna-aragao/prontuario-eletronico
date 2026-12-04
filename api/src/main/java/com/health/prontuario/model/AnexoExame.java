package com.health.prontuario.model;

import jakarta.persistence.*;

/** Conteúdo do arquivo de um exame, sempre cifrado (AES/GCM). Um anexo por exame. */
@Entity
@Table(name = "anexos_exame")
public class AnexoExame {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exame_id", unique = true)
    private Exame exame;

    @Column(nullable = false, length = 8_000_000)
    private byte[] conteudoCifrado;

    protected AnexoExame() { }

    public AnexoExame(Exame exame, byte[] conteudoCifrado) {
        this.exame = exame;
        this.conteudoCifrado = conteudoCifrado;
    }

    public Long getId() { return id; }
    public Exame getExame() { return exame; }
    public byte[] getConteudoCifrado() { return conteudoCifrado; }
}
