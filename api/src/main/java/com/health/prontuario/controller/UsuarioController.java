package com.health.prontuario.controller;

import com.health.prontuario.dto.UsuarioRequest;
import com.health.prontuario.dto.UsuarioResponse;
import com.health.prontuario.dto.SenhaRequest;
import com.health.prontuario.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    /** Recepção cria o acesso de um paciente já cadastrado. */
    @PostMapping("/usuarios")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse criar(@Valid @RequestBody UsuarioRequest req) {
        return service.criarAcessoPaciente(req);
    }

    /** Qualquer usuário logado troca a própria senha. */
    @PutMapping("/me/senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void alterarSenha(Authentication auth, @Valid @RequestBody SenhaRequest req) {
        service.alterarSenha(auth.getName(), req.senhaAtual(), req.novaSenha());
    }

    /** Verifica se o usuário precisa alterar a senha no primeiro login. */
    @GetMapping("/me/senha-alterada")
    public ResponseEntity<Boolean> verificarSenhaAlterada(Authentication auth) {
        Boolean senhaAlterada = service.verificarSenhaAlterada(auth.getName());
        return ResponseEntity.ok(senhaAlterada);
    }
}

