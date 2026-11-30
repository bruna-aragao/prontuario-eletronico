package com.health.prontuario.controller;

import com.health.prontuario.dto.RegistroRequest;
import com.health.prontuario.dto.RegistroResponse;
import com.health.prontuario.service.RegistroService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/pacientes/{id}")
public class RegistroController {

    private final RegistroService service;

    public RegistroController(RegistroService service) {
        this.service = service;
    }

    @PostMapping("/registros")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistroResponse criar(@PathVariable Long id, @Valid @RequestBody RegistroRequest req,
                                  Authentication auth) {
        return service.criar(id, req, auth.getName());
    }

    @GetMapping("/historico")
    public List<RegistroResponse> historico(@PathVariable Long id, Authentication auth) {
        boolean medico = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_MEDICO"));
        return service.historico(id, medico, auth.getName());
    }
}
