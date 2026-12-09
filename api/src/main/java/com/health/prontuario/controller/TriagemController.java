package com.health.prontuario.controller;

import com.health.prontuario.dto.PainelChamadaResponse;
import com.health.prontuario.dto.TriagemRequest;
import com.health.prontuario.dto.TriagemResponse;
import com.health.prontuario.model.PrioridadeManchester;
import com.health.prontuario.model.StatusTriagem;
import com.health.prontuario.service.TriagemService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** Pré-triagem de recepção, fila de espera classificada por risco e painel de chamada com áudio/voz. */
@RestController
@RequestMapping("/triagens")
public class TriagemController {

    private final TriagemService service;

    public TriagemController(TriagemService service) {
        this.service = service;
    }

    public record ChamarRequest(String salaConsultorio) { }

    public record StatusRequest(StatusTriagem status) { }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TriagemResponse registrar(@Valid @RequestBody TriagemRequest req, Authentication auth) {
        return service.registrar(req, auth.getName());
    }

    @GetMapping
    public List<TriagemResponse> listar(
            @RequestParam(required = false) PrioridadeManchester prioridade,
            @RequestParam(required = false) StatusTriagem status,
            @RequestParam(required = false) String medicoDestino,
            Authentication auth) {
        boolean somenteMedico = hasRole(auth, "ROLE_MEDICO")
                && !hasRole(auth, "ROLE_ADMIN")
                && !hasRole(auth, "ROLE_RECEPCAO");
        return service.listar(prioridade, status, medicoDestino, somenteMedico,
                auth != null ? auth.getName() : null);
    }

    @GetMapping("/painel")
    public PainelChamadaResponse painel() {
        return service.painelChamada();
    }

    @PatchMapping("/{id}/chamar")
    public TriagemResponse chamar(@PathVariable Long id,
                                  @RequestBody(required = false) ChamarRequest req,
                                  Authentication auth) {
        return service.chamar(id, req == null ? null : req.salaConsultorio(), auth.getName());
    }

    @PatchMapping("/{id}/status")
    public TriagemResponse alterarStatus(@PathVariable Long id,
                                         @RequestBody StatusRequest req,
                                         Authentication auth) {
        return service.alterarStatus(id, req.status(), auth.getName());
    }

    private static boolean hasRole(Authentication auth, String role) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals(role));
    }
}
