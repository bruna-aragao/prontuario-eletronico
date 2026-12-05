package com.health.prontuario.controller;

import com.health.prontuario.dto.TriagemRequest;
import com.health.prontuario.dto.TriagemResponse;
import com.health.prontuario.service.TriagemService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/triagens")
public class TriagemController {

    private final TriagemService service;

    public TriagemController(TriagemService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TriagemResponse criar(@Valid @RequestBody TriagemRequest req, Authentication auth) {
        return service.criar(req, auth.getName());
    }

    @GetMapping("/{id}")
    public TriagemResponse buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @GetMapping("/paciente/{pacienteId}")
    public List<TriagemResponse> listarPorPaciente(@PathVariable Long pacienteId) {
        return service.listarPorPaciente(pacienteId);
    }

    @GetMapping("/fila/aguardando")
    public List<TriagemResponse> listarAguardando() {
        return service.listarAguardando();
    }

    @PutMapping("/{id}/status")
    public TriagemResponse atualizarStatus(@PathVariable Long id, @RequestParam String status) {
        return service.atualizarStatus(id, status);
    }
}
