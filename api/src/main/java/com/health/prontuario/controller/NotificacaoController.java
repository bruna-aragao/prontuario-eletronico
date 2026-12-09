package com.health.prontuario.controller;

import com.health.prontuario.model.Notificacao;
import com.health.prontuario.service.NotificacaoService;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/notificacoes")
public class NotificacaoController {

    private final NotificacaoService service;

    public NotificacaoController(NotificacaoService service) {
        this.service = service;
    }

    @GetMapping
    public List<Notificacao> listar(Authentication auth) {
        return service.listar(auth.getName());
    }

    @GetMapping("/nao-lidas")
    public Map<String, Long> contarNaoLidas(Authentication auth) {
        return Map.of("total", service.contarNaoLidas(auth.getName()));
    }

    @PatchMapping("/{id}/ler")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void marcarLida(@PathVariable Long id, Authentication auth) {
        service.marcarLida(id, auth.getName());
    }

    @PatchMapping("/ler-todas")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void marcarTodasLidas(Authentication auth) {
        service.marcarTodasLidas(auth.getName());
    }
}
