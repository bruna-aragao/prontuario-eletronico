package com.health.prontuario.controller;

import com.health.prontuario.dto.AutocadastroPacienteRequest;
import com.health.prontuario.dto.UsuarioResponse;
import com.health.prontuario.service.UsuarioService;
import com.health.prontuario.service.RecuperacaoSenhaService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Endpoint público para autocadastro e recuperação de senha. */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UsuarioService service;

    @Autowired
    private RecuperacaoSenhaService recuperacaoSenhaService;

    public AuthController(UsuarioService service) {
        this.service = service;
    }

    @PostMapping("/registrar-paciente")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse registrarPaciente(@Valid @RequestBody AutocadastroPacienteRequest req) {
        return service.autocadastrarPaciente(req);
    }

    @PostMapping("/esqueci-senha")
    public ResponseEntity<String> solicitarRecuperacaoSenha(@RequestParam String login) {
        try {
            recuperacaoSenhaService.criarTokenRecuperacao(login);
            return ResponseEntity.ok("Se a conta existe, um email com instruções de recuperação foi enviado.");
        } catch (Exception e) {
            return ResponseEntity.ok("Se a conta existe, um email com instruções de recuperação foi enviado.");
        }
    }

    @PostMapping("/resetar-senha")
    public ResponseEntity<String> resetarSenha(
            @RequestParam String token,
            @RequestParam String novaSenha) {
        try {
            recuperacaoSenhaService.resetarSenha(token, novaSenha);
            return ResponseEntity.ok("Senha alterada com sucesso!");
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(400).body(e.getMessage());
        }
    }
}
