package com.health.prontuario.controller;

import com.health.prontuario.dto.AgendamentoRequest;
import com.health.prontuario.dto.AgendamentoResponse;
import com.health.prontuario.service.AgendamentoService;
import com.health.prontuario.service.PacienteService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** Agenda de consultas e exames. Recepção/Médico gerenciam tudo; Paciente consulta, agenda e cancela apenas os próprios. */
@RestController
@RequestMapping("/agendamentos")
public class AgendamentoController {

    private final AgendamentoService service;
    private final PacienteService pacientes;

    public AgendamentoController(AgendamentoService service, PacienteService pacientes) {
        this.service = service;
        this.pacientes = pacientes;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AgendamentoResponse criar(@Valid @RequestBody AgendamentoRequest req, Authentication auth) {
        if (isPaciente(auth)) {
            Long proprioId = pacientes.idPorUsuario(auth.getName());
            if (proprioId == null || !proprioId.equals(req.pacienteId())) {
                throw new AccessDeniedException("Você só pode agendar consultas e exames para o seu próprio prontuário.");
            }
        }
        return service.criar(req, auth.getName());
    }

    @GetMapping
    public List<AgendamentoResponse> listar(@RequestParam(required = false) Long pacienteId, Authentication auth) {
        if (isPaciente(auth)) {
            Long proprioId = pacientes.idPorUsuario(auth.getName());
            if (proprioId == null) {
                return List.of();
            }
            return service.listarFuturos(proprioId);
        }
        return service.listarFuturos(pacienteId);
    }

    @PatchMapping("/{id}/cancelar")
    public AgendamentoResponse cancelar(@PathVariable Long id, Authentication auth) {
        return service.cancelar(id, isPaciente(auth), auth != null ? auth.getName() : null);
    }

    @PatchMapping("/{id}/concluir")
    public AgendamentoResponse concluir(@PathVariable Long id) {
        return service.concluir(id);
    }

    private static boolean isPaciente(Authentication auth) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_PACIENTE"));
    }
}
