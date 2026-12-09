package com.health.prontuario.model;

import jakarta.persistence.*;
import java.time.Instant;

/** Código temporário (armazenado apenas em hash SHA-256) para recuperação de senha. */
@Entity
@Table(name = "tokens_recuperacao")
public class TokenRecuperacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String login;

    @Column(nullable = false, length = 64)
    private String codigoHash;

    @Column(nullable = false)
    private Instant expiraEm;

    @Column(nullable = false)
    private boolean usado = false;

    protected TokenRecuperacao() { }

    public TokenRecuperacao(String login, String codigoHash, Instant expiraEm) {
        this.login = Usuario.normalizar(login);
        this.codigoHash = codigoHash;
        this.expiraEm = expiraEm;
    }

    public boolean valido(String hashInformado, Instant agora) {
        return !usado && expiraEm.isAfter(agora) && codigoHash.equals(hashInformado);
    }

    public void marcarUsado() {
        this.usado = true;
    }

    public Long getId() { return id; }
    public String getLogin() { return login; }
    public Instant getExpiraEm() { return expiraEm; }
    public boolean isUsado() { return usado; }
}
