package com.health.prontuario.model;

import jakarta.persistence.*;
import java.time.Instant;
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

    @Column(length = 120)
    private String nomeExibicao;

    @Column(length = 120)
    private String email;

    @Column(length = 30)
    private String telefone;

    @Column(length = 40)
    private String registroProfissional;

    @Column(length = 80)
    private String especialidade;

    @Column(length = 14)
    private String cpf;

    @Column(nullable = false)
    private boolean precisaTrocarSenha = false;

    @Column(nullable = false)
    private boolean ativo = true;

    /** Indica se o usuário já aceitou formalmente o Termo de Privacidade (LGPD) no portal. */
    @Column
    private Boolean termoLgpdAceito = false;

    /** Data e hora em que o aceite do Termo de Privacidade (LGPD) foi registrado. */
    @Column
    private Instant termoLgpdAceitoEm;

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
        this.nomeExibicao = this.login;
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

    public void atualizarDadosPerfil(String nomeExibicao, String email, String telefone, String registroProfissional) {
        this.nomeExibicao = limpar(nomeExibicao);
        this.email = limpar(email);
        this.telefone = limpar(telefone);
        this.registroProfissional = limpar(registroProfissional);
    }

    public void definirEspecialidade(String especialidade) {
        this.especialidade = limpar(especialidade);
    }

    public void definirCpf(String cpf) {
        this.cpf = limpar(cpf);
    }

    public void definirPrecisaTrocarSenha(boolean precisa) {
        this.precisaTrocarSenha = precisa;
    }

    public void definirAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    private static String limpar(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.trim();
    }

    public Long getId() { return id; }
    public String getLogin() { return login; }
    public String getSenhaHash() { return senhaHash; }
    public PerfilUsuario getPerfil() { return perfil; }
    public String getNomeExibicao() { return nomeExibicao != null ? nomeExibicao : login; }
    public String getEmail() { return email; }
    public String getTelefone() { return telefone; }
    public String getRegistroProfissional() { return registroProfissional; }
    public String getEspecialidade() { return especialidade; }
    public String getCpf() { return cpf; }
    public boolean isPrecisaTrocarSenha() { return precisaTrocarSenha; }
    public boolean isAtivo() { return ativo; }
    public boolean isTermoLgpdAceito() { return Boolean.TRUE.equals(termoLgpdAceito); }
    public Instant getTermoLgpdAceitoEm() { return termoLgpdAceitoEm; }

    /** Registra o aceite dos termos de privacidade da LGPD no primeiro acesso do titular. */
    public void registrarAceiteLgpd(Instant instante) {
        this.termoLgpdAceito = true;
        this.termoLgpdAceitoEm = instante;
    }

    @Override
    public String toString() { return "Usuario{login=" + login + ", perfil=" + perfil + "}"; }
}
