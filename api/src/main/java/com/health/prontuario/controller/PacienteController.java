package com.health.prontuario.controller;

import com.health.prontuario.dto.DadosClinicosRequest;
import com.health.prontuario.dto.PacienteRequest;
import com.health.prontuario.dto.PacienteResponse;
import com.health.prontuario.service.PacienteService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/pacientes")
public class PacienteController {

    private final PacienteService service;

    public PacienteController(PacienteService service) {
        this.service = service;
    }

    @GetMapping
    public List<PacienteResponse> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public PacienteResponse buscar(@PathVariable Long id, Authentication auth) {
        boolean equipe = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_MEDICO")
                        || a.getAuthority().equals("ROLE_RECEPCAO"));
        return service.buscarVisao(id, equipe, auth.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PacienteResponse criar(@Valid @RequestBody PacienteRequest req) {
        return service.criar(req);
    }

    @PutMapping("/{id}/dados-clinicos")
    public PacienteResponse atualizarDadosClinicos(@PathVariable Long id,
                                                       @Valid @RequestBody DadosClinicosRequest req) {
        return service.atualizarDadosClinicos(id, req);
    }
}
