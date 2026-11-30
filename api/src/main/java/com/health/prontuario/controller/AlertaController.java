package com.health.prontuario.controller;

import com.health.prontuario.dto.AlertaResponse;
import com.health.prontuario.service.AlertaService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/alertas")
public class AlertaController {

    private final AlertaService service;

    public AlertaController(AlertaService service) {
        this.service = service;
    }

    @GetMapping
    public List<AlertaResponse> listar(@RequestParam(required = false) Long pacienteId) {
        return service.listar(pacienteId);
    }
}
