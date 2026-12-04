package com.health.prontuario.controller;

import com.health.prontuario.dto.MeResponse;
import com.health.prontuario.service.PacienteService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Usado pelo cliente desktop logo após o login, para saber quais telas mostrar. */
@RestController
public class MeController {

    private final PacienteService pacientes;

    public MeController(PacienteService pacientes) {
        this.pacientes = pacientes;
    }

    @GetMapping("/me")
    public MeResponse me(Authentication auth) {
        String perfil = auth.getAuthorities().stream()
                .map(a -> a.getAuthority())
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring("ROLE_".length()))
                .findFirst().orElse("DESCONHECIDO");
        Long pacienteId = "PACIENTE".equals(perfil) ? pacientes.idPorUsuario(auth.getName()) : null;
        return new MeResponse(auth.getName(), perfil, pacienteId);
    }
}
