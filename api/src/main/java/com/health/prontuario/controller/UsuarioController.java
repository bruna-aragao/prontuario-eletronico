package com.health.prontuario.controller;

import com.health.prontuario.dto.MedicoResumoResponse;
import com.health.prontuario.dto.SenhaRequest;
import com.health.prontuario.dto.UsuarioRequest;
import com.health.prontuario.dto.UsuarioResponse;
import com.health.prontuario.service.UsuarioService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    /** Recepção/Admin cria o acesso de um paciente já cadastrado (troca obrigatória no 1º acesso). */
    @PostMapping("/usuarios")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse criar(@Valid @RequestBody UsuarioRequest req) {
        return service.criarAcessoPaciente(req);
    }

    /** Qualquer usuário autenticado lista médicos ativos para agendamento/triagem. */
    @GetMapping("/medicos")
    public List<MedicoResumoResponse> listarMedicos() {
        return service.listarMedicosAtivos();
    }

    /** Qualquer usuário logado troca a própria senha. */
    @PutMapping("/me/senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void alterarSenha(Authentication auth, @Valid @RequestBody SenhaRequest req) {
        service.alterarSenha(auth.getName(), req.senhaAtual(), req.novaSenha());
    }
}
