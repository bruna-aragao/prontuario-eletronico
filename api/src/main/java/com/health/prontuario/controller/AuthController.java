package com.health.prontuario.controller;

import com.health.prontuario.dto.AutocadastroPacienteRequest;
import com.health.prontuario.dto.UsuarioResponse;
import com.health.prontuario.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Endpoint público para autocadastro exclusivo de pacientes. Colaboradores são criados pela TI. */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UsuarioService service;

    public AuthController(UsuarioService service) {
        this.service = service;
    }

    @PostMapping("/registrar-paciente")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse registrarPaciente(@Valid @RequestBody AutocadastroPacienteRequest req) {
        return service.autocadastrarPaciente(req);
    }
}
