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
        String cpf,
        String susNumero,
        String numero,
        String complemento,
        String cidade,
        String estado,
        String cep) {

    // Construtor compatível com os dados iniciais (apenas 10 campos)
    public PacienteRequest(String nome, LocalDate dataNascimento, String usuario,
                          String email, String telefone, String tipoSanguineo,
                          String alergias, String comorbidades, String contatoEmergencia,
                          String endereco) {
        this(nome, dataNascimento, usuario, email, telefone, tipoSanguineo, alergias,
             comorbidades, contatoEmergencia, endereco, null, null, null, null, null, null, null);
    }

    // Construtor minimalista (apenas nome, data nascimento, usuário)
    public PacienteRequest(String nome, LocalDate dataNascimento, String usuario) {
        this(nome, dataNascimento, usuario, null, null, null, null, null, null, null, null, null, null, null, null, null, null);
    }
}
