package com.health.prontuario.dto;

import com.health.prontuario.model.PerfilUsuario;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AdminUsuarioRequest(
        @NotBlank String login,
        @NotBlank @Size(min = 8, max = 72) String senha,
        @NotNull PerfilUsuario perfil,
        String nomeExibicao,
        String email,
        String telefone,
        String registroProfissional,
        String especialidade,
        String cpf,
        Long pacienteId) { }
