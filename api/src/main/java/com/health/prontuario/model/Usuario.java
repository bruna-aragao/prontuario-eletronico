package com.health.prontuario.model;

import jakarta.persistence.*;
import java.util.regex.Pattern;

/**
 * Conta de acesso ao sistema. Guarda somente o hash BCrypt da senha, nunca a senha.
 * O login é sempre em minúsculas (3 a 30 caracteres: letras, números, ponto, hífen e sublinhado).
 */
@Entity
@Table(name = "usuarios")
public class Usuario {

    private static final Pattern LOGIN_VALIDO = Pattern.compile("[a-z0-9._-]{3,30}");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String login;

    @Column(nullable = false)
    private String senhaHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PerfilUsuario perfil;

    protected Usuario() { }

    public Usuario(String login, String senhaHash, PerfilUsuario perfil) {
        this.login = normalizar(login);
        if (!LOGIN_VALIDO.matcher(this.login).matches()) {
            throw new IllegalArgumentException(
                    "Login inválido. Use de 3 a 30 caracteres: letras minúsculas, números, ponto, hífen ou sublinhado.");
        }
        if (senhaHash == null || senhaHash.isBlank() || perfil == null) {
            throw new IllegalArgumentException("Senha e perfil são obrigatórios");
        }
        this.senhaHash = senhaHash;
        this.perfil = perfil;
    }

    /** Remove espaços e usa minúsculas, para "Bruna " e "bruna" serem o mesmo login. */
    public static String normalizar(String login) {
        return login == null ? "" : login.trim().toLowerCase(java.util.Locale.ROOT);
    }

    public void trocarSenhaHash(String novoHash) {
        if (novoHash == null || novoHash.isBlank()) {
            throw new IllegalArgumentException("Senha inválida");
        }
        this.senhaHash = novoHash;
    }

    public Long getId() { return id; }
    public String getLogin() { return login; }
    public String getSenhaHash() { return senhaHash; }
    public PerfilUsuario getPerfil() { return perfil; }

    @Override
    public String toString() { return "Usuario{login=" + login + ", perfil=" + perfil + "}"; }
}
