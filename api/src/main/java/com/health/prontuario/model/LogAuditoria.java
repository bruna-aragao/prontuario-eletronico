package com.health.prontuario.model;

import jakarta.persistence.*;
import java.time.Instant;

/** Registro de auditoria LGPD para rastrear acessos e alterações sensíveis. */
@Entity
@Table(name = "logs_auditoria")
public class LogAuditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String usuarioLogin;

    @Column(nullable = false, length = 60)
    private String acao;

    @Column(nullable = false, length = 300)
    private String detalhe;

    @Column(nullable = false)
    private Instant ocorridoEm = Instant.now();

    protected LogAuditoria() { }

    public LogAuditoria(String usuarioLogin, String acao, String detalhe) {
        this.usuarioLogin = usuarioLogin == null ? "sistema" : Usuario.normalizar(usuarioLogin);
        this.acao = acao;
        this.detalhe = detalhe;
    }

    public Long getId() { return id; }
    public String getUsuarioLogin() { return usuarioLogin; }
    public String getAcao() { return acao; }
    public String getDetalhe() { return detalhe; }
    public Instant getOcorridoEm() { return ocorridoEm; }
}
