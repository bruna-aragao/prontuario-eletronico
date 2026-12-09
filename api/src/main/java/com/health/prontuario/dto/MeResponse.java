package com.health.prontuario.dto;

/** Dados do usuário autenticado e do prontuário vinculado (quando perfil = PACIENTE). */
public record MeResponse(
        String login,
        String perfil,
        Long pacienteId,
        String nomeExibicao,
        String email,
        String telefone,
        String registroProfissional,
        String especialidade,
        boolean precisaTrocarSenha,
        String tipoSanguineo,
        String alergias,
        String comorbidades,
        String contatoEmergencia,
        String endereco) {

    public MeResponse(String login, String perfil, Long pacienteId) {
        this(login, perfil, pacienteId, login, null, null, null, null, false, null, null, null, null, null);
    }
}
