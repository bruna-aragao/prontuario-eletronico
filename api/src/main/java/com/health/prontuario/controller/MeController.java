package com.health.prontuario.controller;

import com.health.prontuario.dto.MeResponse;
import com.health.prontuario.dto.PerfilUpdateRequest;
import com.health.prontuario.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador com endpoints da própria conta autenticada (/me):
 * leitura de perfil, edição de dados pessoais e registro do aceite LGPD.
 */
@RestController
public class MeController {

    private final UsuarioService usuarios;

    public MeController(UsuarioService usuarios) {
        this.usuarios = usuarios;
    }

    @GetMapping("/me")
    public MeResponse me(Authentication auth) {
        return usuarios.perfilDe(auth.getName());
    }

    @PutMapping("/me")
    public MeResponse atualizarPerfil(Authentication auth, @Valid @RequestBody PerfilUpdateRequest req) {
        return usuarios.atualizarPerfil(auth.getName(), req);
    }

    /** Endpoint chamado quando o usuário confirma a leitura e aceite do termo da LGPD. */
    @PostMapping("/me/aceitar-lgpd")
    public MeResponse aceitarLgpd(Authentication auth) {
        return usuarios.aceitarTermoLgpd(auth.getName());
    }
}
