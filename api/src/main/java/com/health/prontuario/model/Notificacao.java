package com.health.prontuario.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "notificacoes")
public class Notificacao {

    public enum TipoNotificacao {
        INFO, ALERTA, CRITICA, LEMBRETE
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false, length = 100)
    private String titulo;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String mensagem;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoNotificacao tipo;

    @Column(nullable = false)
    private Boolean lida = false;

    @Column(nullable = false, updatable = false)
    private LocalDateTime dataCriacao = LocalDateTime.now();

    @Column
    private LocalDateTime dataLeitura;

    @Column(length = 255)
    private String link;

    protected Notificacao() { }

    public Notificacao(Usuario usuario, String titulo, String mensagem, TipoNotificacao tipo) {
        if (usuario == null || titulo == null || mensagem == null || tipo == null) {
            throw new IllegalArgumentException("Todos os campos são obrigatórios");
        }
        this.usuario = usuario;
        this.titulo = titulo;
        this.mensagem = mensagem;
        this.tipo = tipo;
    }

    public void marcarComoLida() {
        this.lida = true;
        this.dataLeitura = LocalDateTime.now();
    }

    // Getters
    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public String getTitulo() { return titulo; }
    public String getMensagem() { return mensagem; }
    public TipoNotificacao getTipo() { return tipo; }
    public Boolean getLida() { return lida; }
    public LocalDateTime getDataCriacao() { return dataCriacao; }
    public LocalDateTime getDataLeitura() { return dataLeitura; }
    public String getLink() { return link; }

    public void setLink(String link) {
        this.link = link;
    }

    @Override
    public String toString() {
        return "Notificacao{" +
                "id=" + id +
                ", titulo='" + titulo + '\'' +
                ", tipo=" + tipo +
                ", lida=" + lida +
                '}';
    }
}
