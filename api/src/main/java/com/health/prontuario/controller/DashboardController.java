package com.health.prontuario.controller;

import com.health.prontuario.dto.DashboardResumoResponse;
import com.health.prontuario.service.DashboardService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST da Tela Inicial (/dashboard/resumo).
 * Entrega métricas, agenda do dia, fila de espera e alertas filtrados conforme o perfil autenticado.
 */
@RestController
@RequestMapping("/dashboard")
public class DashboardController {

    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping("/resumo")
    public DashboardResumoResponse resumo(Authentication auth) {
        boolean isAdmin = hasRole(auth, "ROLE_ADMIN");
        boolean isRecepcao = hasRole(auth, "ROLE_RECEPCAO");
        boolean isMedico = hasRole(auth, "ROLE_MEDICO");
        boolean somenteMedico = isMedico && !isAdmin && !isRecepcao;
        boolean incluirAlertasClinicos = isMedico || isAdmin;
        return service.resumo(auth.getName(), somenteMedico, incluirAlertasClinicos);
    }

    private static boolean hasRole(Authentication auth, String role) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals(role));
    }
}
