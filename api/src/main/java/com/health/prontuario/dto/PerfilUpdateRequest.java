package com.health.prontuario.dto;

import jakarta.validation.constraints.Size;

/** Atualização de dados pessoais pelo próprio usuário autenticado. */
public record PerfilUpdateRequest(
        @Size(max = 120) String nomeExibicao,
        @Size(max = 120) String email,
        @Size(max = 30) String telefone,
        @Size(max = 40) String registroProfissional,
        @Size(max = 150) String contatoEmergencia,
        @Size(max = 250) String endereco) { }
