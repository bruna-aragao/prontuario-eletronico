package com.health.prontuario.dto;

import com.health.prontuario.model.Usuario;

public record MedicoResumoResponse(
        String login,
        String nomeExibicao,
        String especialidade,
        String registroProfissional) {

    public static MedicoResumoResponse de(Usuario u) {
        return new MedicoResumoResponse(u.getLogin(), u.getNomeExibicao(), u.getEspecialidade(), u.getRegistroProfissional());
    }
}
