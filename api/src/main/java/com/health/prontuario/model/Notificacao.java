package com.health.prontuario.model;

import jakarta.persistence.*;
import java.time.Instant;

/** Notificação entregue no sino do sistema para qualquer perfil de usuário. */
@Entity
@Table(name = "notificacoes")
public class Notificacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String destinatarioLogin;

    @Column(nullable = false, length = 120)
    private String titulo;

    @Column(nullable = false, length = 400)
    private String mensagem;

    @Column(nullable = false, length = 30)
    private String categoria;

    @Column(length = 80)
    private String rotaDestino;

    @Column(nullable = false)
    private boolean lida = false;

    @Column(nullable = false)
    private Instant criadoEm = Instant.now();

    protected Notificacao() { }

    public Notificacao(String destinatarioLogin, String titulo, String mensagem,
                       String categoria, String rotaDestino) {
        this.destinatarioLogin = Usuario.normalizar(destinatarioLogin);
        this.titulo = titulo;
        this.mensagem = mensagem;
        this.categoria = categoria;
        this.rotaDestino = rotaDestino;
    }

    public void marcarLida() {
        this.lida = true;
    }

    public Long getId() { return id; }
    public String getDestinatarioLogin() { return destinatarioLogin; }
    public String getTitulo() { return titulo; }
    public String getMensagem() { return mensagem; }
    public String getCategoria() { return categoria; }
    public String getRotaDestino() { return rotaDestino; }
    public boolean isLida() { return lida; }
    public Instant getCriadoEm() { return criadoEm; }
}
