package com.health.prontuario.dto;

import com.health.prontuario.model.Usuario;

/** Nunca devolve senha nem hash. */
public record UsuarioResponse(Long id, String login, String perfil, Long pacienteId) {
    public static UsuarioResponse de(Usuario u, Long pacienteId) {
        return new UsuarioResponse(u.getId(), u.getLogin(), u.getPerfil().name(), pacienteId);
    }
}
