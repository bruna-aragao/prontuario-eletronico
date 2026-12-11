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

/**
 * Controlador REST de pacientes (/pacientes).
 * Expõe listagem com filtro para a equipe clínica, ficha detalhada com controle de dono
 * e atualização dos dados cadastrais e clínicos basais.
 */
@RestController
@RequestMapping("/pacientes")
public class PacienteController {

    private final PacienteService service;

    public PacienteController(PacienteService service) {
        this.service = service;
    }

    @GetMapping
    public List<PacienteResponse> listar(@RequestParam(required = false) String busca) {
        return service.listar(busca);
    }

    @GetMapping("/{id}")
    public PacienteResponse buscar(@PathVariable Long id, Authentication auth) {
        boolean equipe = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_MEDICO")
                        || a.getAuthority().equals("ROLE_RECEPCAO")
                        || a.getAuthority().equals("ROLE_ADMIN"));
        return service.buscarVisao(id, equipe, auth.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PacienteResponse criar(@Valid @RequestBody PacienteRequest req, Authentication auth) {
        String autor = auth != null ? auth.getName() : "sistema";
        return service.criar(req, autor);
    }

    @PutMapping("/{id}")
    public PacienteResponse atualizar(@PathVariable Long id,
                                      @Valid @RequestBody PacienteRequest req,
                                      Authentication auth) {
        return service.atualizarCompleto(id, req, auth != null ? auth.getName() : "sistema");
    }

    @PutMapping("/{id}/dados-clinicos")
    public PacienteResponse atualizarDadosClinicos(@PathVariable Long id,
                                                   @Valid @RequestBody DadosClinicosRequest req) {
        return service.atualizarDadosClinicos(id, req);
    }
}
