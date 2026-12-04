package com.health.prontuario.controller;

import com.health.prontuario.dto.MeResponse;
import com.health.prontuario.dto.PerfilUpdateRequest;
import com.health.prontuario.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Perfil e edição de informações pessoais do usuário autenticado. */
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
}
