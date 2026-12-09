package com.health.prontuario.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
public class Paciente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false)
    private LocalDate dataNascimento;

    /** Login do paciente no sistema (opcional; liga o perfil PACIENTE ao seu prontuário). */
    @Column(unique = true)
    private String usuario;

    @Column(length = 120)
    private String email;

    @Column(length = 30)
    private String telefone;

    @Column(length = 10)
    private String tipoSanguineo;

    @Column(length = 500)
    private String alergias;

    @Column(length = 500)
    private String comorbidades;

    @Column(length = 150)
    private String contatoEmergencia;

    @Column(length = 250)
    private String endereco;

    @Column(length = 120)
    private String nomeSocial;

    @Column(length = 14)
    private String cpf;

    @Column(length = 20)
    private String cns;

    @Column(length = 30)
    private String sexoBiologico;

    @Column(length = 40)
    private String identidadeGenero;

    @Column(length = 30)
    private String racaCor;

    @Column(length = 120)
    private String nomeMae;

    @Column(length = 120)
    private String nomePai;

    @Column(length = 60)
    private String nacionalidade;

    @Column(length = 80)
    private String naturalidade;

    @Column(length = 12)
    private String cep;

    @Column(length = 150)
    private String logradouro;

    @Column(length = 20)
    private String numero;

    @Column(length = 60)
    private String complemento;

    @Column(length = 80)
    private String bairro;

    @Column(length = 80)
    private String municipio;

    @Column(length = 4)
    private String uf;

    @Column(length = 500)
    private String medicamentosUsoContinuo;

    private Boolean gestante;

    @Column(length = 150)
    private String deficiencia;

    protected Paciente() { }

    public Paciente(String nome, LocalDate dataNascimento, String usuario) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Nome é obrigatório");
        }
        if (dataNascimento == null || dataNascimento.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Data de nascimento inválida");
        }
        this.nome = nome.trim();
        this.dataNascimento = dataNascimento;
        this.usuario = (usuario == null || usuario.isBlank()) ? null : usuario.trim();
    }

    /** Liga o prontuário ao login de uma conta PACIENTE. */
    public void vincularUsuario(String login) {
        if (login == null || login.isBlank()) {
            throw new IllegalArgumentException("Login inválido");
        }
        this.usuario = login.trim();
    }

    public void atualizarDadosPessoais(String nome, String email, String telefone,
                                       String contatoEmergencia, String endereco) {
        if (nome != null && !nome.isBlank()) {
            this.nome = nome.trim();
        }
        this.email = limpar(email);
        this.telefone = limpar(telefone);
        this.contatoEmergencia = limpar(contatoEmergencia);
        this.endereco = limpar(endereco);
    }

    public void atualizarDadosClinicos(String tipoSanguineo, String alergias, String comorbidades) {
        this.tipoSanguineo = limpar(tipoSanguineo);
        this.alergias = limpar(alergias);
        this.comorbidades = limpar(comorbidades);
    }

    public void atualizarDataNascimento(LocalDate dataNascimento) {
        if (dataNascimento != null) {
            if (dataNascimento.isAfter(LocalDate.now())) {
                throw new IllegalArgumentException("Data de nascimento inválida");
            }
            this.dataNascimento = dataNascimento;
        }
    }

    public void atualizarDadosSus(String nomeSocial, String cpf, String cns, String sexoBiologico,
                                  String identidadeGenero, String racaCor, String nomeMae, String nomePai,
                                  String nacionalidade, String naturalidade, String cep, String logradouro,
                                  String numero, String complemento, String bairro, String municipio, String uf,
                                  String medicamentosUsoContinuo, Boolean gestante, String deficiencia) {
        this.nomeSocial = limpar(nomeSocial);
        this.cpf = limpar(cpf);
        this.cns = limpar(cns);
        this.sexoBiologico = limpar(sexoBiologico);
        this.identidadeGenero = limpar(identidadeGenero);
        this.racaCor = limpar(racaCor);
        this.nomeMae = limpar(nomeMae);
        this.nomePai = limpar(nomePai);
        this.nacionalidade = limpar(nacionalidade);
        this.naturalidade = limpar(naturalidade);
        this.cep = limpar(cep);
        this.logradouro = limpar(logradouro);
        this.numero = limpar(numero);
        this.complemento = limpar(complemento);
        this.bairro = limpar(bairro);
        this.municipio = limpar(municipio);
        this.uf = limpar(uf);
        this.medicamentosUsoContinuo = limpar(medicamentosUsoContinuo);
        this.gestante = gestante;
        this.deficiencia = limpar(deficiencia);
    }

    private static String limpar(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.trim();
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public LocalDate getDataNascimento() { return dataNascimento; }
    public String getUsuario() { return usuario; }
    public String getEmail() { return email; }
    public String getTelefone() { return telefone; }
    public String getTipoSanguineo() { return tipoSanguineo; }
    public String getAlergias() { return alergias; }
    public String getComorbidades() { return comorbidades; }
    public String getContatoEmergencia() { return contatoEmergencia; }
    public String getEndereco() { return endereco; }
    public String getNomeSocial() { return nomeSocial; }
    public String getCpf() { return cpf; }
    public String getCns() { return cns; }
    public String getSexoBiologico() { return sexoBiologico; }
    public String getIdentidadeGenero() { return identidadeGenero; }
    public String getRacaCor() { return racaCor; }
    public String getNomeMae() { return nomeMae; }
    public String getNomePai() { return nomePai; }
    public String getNacionalidade() { return nacionalidade; }
    public String getNaturalidade() { return naturalidade; }
    public String getCep() { return cep; }
    public String getLogradouro() { return logradouro; }
    public String getNumero() { return numero; }
    public String getComplemento() { return complemento; }
    public String getBairro() { return bairro; }
    public String getMunicipio() { return municipio; }
    public String getUf() { return uf; }
    public String getMedicamentosUsoContinuo() { return medicamentosUsoContinuo; }
    public Boolean getGestante() { return gestante; }
    public String getDeficiencia() { return deficiencia; }

    @Override
    public String toString() { return "Paciente{id=" + id + ", nome=" + nome + "}"; }
}
