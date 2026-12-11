package com.health.prontuario.controller;

import com.health.prontuario.config.JwtService;
import com.health.prontuario.dto.AutocadastroPacienteRequest;
import com.health.prontuario.dto.EsqueciSenhaRequest;
import com.health.prontuario.dto.LoginRequest;
import com.health.prontuario.dto.LoginResponse;
import com.health.prontuario.dto.MeResponse;
import com.health.prontuario.dto.RedefinirSenhaRequest;
import com.health.prontuario.dto.UsuarioResponse;
import com.health.prontuario.service.UsuarioService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints públicos de autenticação JWT, autocadastro de paciente e recuperação de senha. */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UsuarioService service;
    private final JwtService jwtService;

    public AuthController(UsuarioService service, JwtService jwtService) {
        this.service = service;
        this.jwtService = jwtService;
    }

    /** Realiza autenticação com login, senha e verificação do portal selecionado (Paciente ou Funcionário). */
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest req) {
        MeResponse usuario = service.autenticar(req.login(), req.senha(), req.tipoAcesso());
        String token = jwtService.gerarToken(usuario.login(), usuario.perfil());
        return new LoginResponse(token, usuario);
    }

    @PostMapping("/registrar-paciente")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse registrarPaciente(@Valid @RequestBody AutocadastroPacienteRequest req) {
        return service.autocadastrarPaciente(req);
    }

    @PostMapping("/esqueci-senha")
    public Map<String, String> esqueciSenha(@Valid @RequestBody EsqueciSenhaRequest req) {
        service.solicitarRecuperacao(req.login(), req.emailOuCpf());
        return Map.of("mensagem",
                "Se o usuário e o dado de confirmação estiverem corretos, um código de verificação foi gerado.");
    }

    @PostMapping("/redefinir-senha")
    public Map<String, String> redefinirSenha(@Valid @RequestBody RedefinirSenhaRequest req) {
        service.redefinirSenhaComToken(req.login(), req.codigo(), req.novaSenha());
        return Map.of("mensagem", "Senha redefinida com sucesso! Você já pode entrar com a nova senha.");
    }
}
