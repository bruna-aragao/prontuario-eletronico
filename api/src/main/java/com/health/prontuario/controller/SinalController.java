package com.health.prontuario.controller;

import com.health.prontuario.dto.SinalHistoricoResponse;
import com.health.prontuario.dto.SinalRequest;
import com.health.prontuario.dto.SinalResponse;
import com.health.prontuario.service.SinalService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/pacientes/{id}/sinais")
public class SinalController {

    private final SinalService service;

    public SinalController(SinalService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SinalResponse registrar(@PathVariable Long id, @Valid @RequestBody SinalRequest req,
                                   Authentication auth) {
        return service.registrar(id, req, auth.getName());
    }

    @GetMapping
    public List<SinalHistoricoResponse> listar(@PathVariable Long id, Authentication auth) {
        boolean medico = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_MEDICO") || a.getAuthority().equals("ROLE_ADMIN"));
        return service.listar(id, medico, auth.getName());
    }
}
