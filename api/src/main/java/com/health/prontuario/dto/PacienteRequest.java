package com.health.prontuario.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import java.time.LocalDate;

public record PacienteRequest(
        @NotBlank String nome,
        @NotNull @Past LocalDate dataNascimento,
        String usuario,
        String email,
        String telefone,
        String tipoSanguineo,
        String alergias,
        String comorbidades,
        String contatoEmergencia,
        String endereco,
        String nomeSocial,
        String cpf,
        String cns,
        String sexoBiologico,
        String identidadeGenero,
        String racaCor,
        String nomeMae,
        String nomePai,
        String nacionalidade,
        String naturalidade,
        String cep,
        String logradouro,
        String numero,
        String complemento,
        String bairro,
        String municipio,
        String uf,
        String medicamentosUsoContinuo,
        Boolean gestante,
        String deficiencia) {

    public PacienteRequest(String nome, LocalDate dataNascimento, String usuario) {
        this(nome, dataNascimento, usuario, null, null, null, null, null, null, null);
    }

    public PacienteRequest(String nome, LocalDate dataNascimento, String usuario, String email,
                           String telefone, String tipoSanguineo, String alergias, String comorbidades,
                           String contatoEmergencia, String endereco) {
        this(nome, dataNascimento, usuario, email, telefone, tipoSanguineo, alergias, comorbidades,
                contatoEmergencia, endereco, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null);
    }
}
