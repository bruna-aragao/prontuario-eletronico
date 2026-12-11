package com.health.prontuario.dto;

import java.time.Instant;

/**
 * Dados do usuário autenticado e do prontuário vinculado (quando perfil = PACIENTE),
 * incluindo a situação do aceite formal dos termos da LGPD.
 */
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
        String endereco,
        boolean termoLgpdAceito,
        Instant termoLgpdAceitoEm) {

    /** Construtor reduzido mantido para compatibilidade com testes de integração anteriores. */
    public MeResponse(String login, String perfil, Long pacienteId) {
        this(login, perfil, pacienteId, login, null, null, null, null, false, null, null, null, null, null, false, null);
    }

    /** Construtor intermediário mantido para compatibilidade com chamadas legadas de 14 campos. */
    public MeResponse(String login, String perfil, Long pacienteId, String nomeExibicao, String email,
                      String telefone, String registroProfissional, String especialidade,
                      boolean precisaTrocarSenha, String tipoSanguineo, String alergias,
                      String comorbidades, String contatoEmergencia, String endereco) {
        this(login, perfil, pacienteId, nomeExibicao, email, telefone, registroProfissional,
                especialidade, precisaTrocarSenha, tipoSanguineo, alergias, comorbidades,
                contatoEmergencia, endereco, false, null);
    }
}
