package com.health.prontuario.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "tokens_recuperacao_senha")
public class TokenRecuperacaoSenha {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false, unique = true, length = 255)
    private String token;

    @Column(nullable = false)
    private LocalDateTime dataCriacao = LocalDateTime.now();

    @Column(nullable = false)
    private LocalDateTime dataExpiracao;

    @Column(nullable = false)
    private Boolean utilizado = false;

    @Column
    private LocalDateTime dataUtilizacao;

    protected TokenRecuperacaoSenha() { }

    public TokenRecuperacaoSenha(Usuario usuario, String token, int minutosValidade) {
        if (usuario == null || token == null || token.isBlank()) {
            throw new IllegalArgumentException("Usuário e token são obrigatórios");
        }
        this.usuario = usuario;
        this.token = token;
        this.dataExpiracao = LocalDateTime.now().plusMinutes(minutosValidade);
    }

    public boolean isValido() {
        return !utilizado && LocalDateTime.now().isBefore(dataExpiracao);
    }

    public void marcarComoUtilizado() {
        this.utilizado = true;
        this.dataUtilizacao = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public String getToken() { return token; }
    public LocalDateTime getDataCriacao() { return dataCriacao; }
    public LocalDateTime getDataExpiracao() { return dataExpiracao; }
    public Boolean getUtilizado() { return utilizado; }
    public LocalDateTime getDataUtilizacao() { return dataUtilizacao; }

    @Override
    public String toString() {
        return "TokenRecuperacaoSenha{" +
                "id=" + id +
                ", usuario=" + usuario +
                ", válido=" + isValido() +
                '}';
    }
}
