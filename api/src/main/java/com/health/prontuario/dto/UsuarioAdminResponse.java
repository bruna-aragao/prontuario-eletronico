package com.health.prontuario.dto;

import com.health.prontuario.model.Usuario;

public record UsuarioAdminResponse(
        Long id,
        String login,
        String perfil,
        String nomeExibicao,
        String email,
        String telefone,
        String registroProfissional,
        String especialidade,
        String cpf,
        boolean ativo,
        boolean precisaTrocarSenha,
        Long pacienteId) {

    public static UsuarioAdminResponse de(Usuario u, Long pacienteId) {
        return new UsuarioAdminResponse(
                u.getId(), u.getLogin(), u.getPerfil().name(), u.getNomeExibicao(),
                u.getEmail(), u.getTelefone(), u.getRegistroProfissional(),
                u.getEspecialidade(), u.getCpf(), u.isAtivo(), u.isPrecisaTrocarSenha(), pacienteId);
    }
}
