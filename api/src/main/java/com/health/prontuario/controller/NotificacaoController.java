package com.health.prontuario.controller;

import com.health.prontuario.dto.NotificacaoRequest;
import com.health.prontuario.dto.NotificacaoResponse;
import com.health.prontuario.model.Notificacao;
import com.health.prontuario.model.Usuario;
import com.health.prontuario.repository.NotificacaoRepository;
import com.health.prontuario.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/notificacoes")
public class NotificacaoController {

    @Autowired
    private NotificacaoRepository notificacaoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @GetMapping
    public ResponseEntity<Page<NotificacaoResponse>> listarNotificacoes(
            Authentication auth,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Usuario usuario = usuarioRepository.findByLogin(auth.getName()).orElseThrow();
        Pageable pageable = PageRequest.of(page, size);
        Page<Notificacao> notificacoes = notificacaoRepository.findByUsuarioOrderByDataCriacaoDesc(usuario, pageable);

        return ResponseEntity.ok(notificacoes.map(this::toResponse));
    }

    @GetMapping("/nao-lidas")
    public ResponseEntity<List<NotificacaoResponse>> listarNaoLidas(Authentication auth) {
        Usuario usuario = usuarioRepository.findByLogin(auth.getName()).orElseThrow();
        List<Notificacao> notificacoes = notificacaoRepository.findByUsuarioAndLidaFalseOrderByDataCriacaoDesc(usuario);

        return ResponseEntity.ok(
                notificacoes.stream()
                        .map(this::toResponse)
                        .collect(Collectors.toList())
        );
    }

    @GetMapping("/contar-nao-lidas")
    public ResponseEntity<Long> contarNaoLidas(Authentication auth) {
        Usuario usuario = usuarioRepository.findByLogin(auth.getName()).orElseThrow();
        long count = notificacaoRepository.countByUsuarioAndLidaFalse(usuario);
        return ResponseEntity.ok(count);
    }

    @PutMapping("/{id}/marcar-como-lida")
    public ResponseEntity<NotificacaoResponse> marcarComoLida(
            @PathVariable Long id,
            Authentication auth) {

        Usuario usuario = usuarioRepository.findByLogin(auth.getName()).orElseThrow();
        Notificacao notificacao = notificacaoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Notificação não encontrada"));

        if (!notificacao.getUsuario().getId().equals(usuario.getId())) {
            return ResponseEntity.status(403).build();
        }

        notificacao.marcarComoLida();
        notificacaoRepository.save(notificacao);

        return ResponseEntity.ok(toResponse(notificacao));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletarNotificacao(
            @PathVariable Long id,
            Authentication auth) {

        Usuario usuario = usuarioRepository.findByLogin(auth.getName()).orElseThrow();
        Notificacao notificacao = notificacaoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Notificação não encontrada"));

        if (!notificacao.getUsuario().getId().equals(usuario.getId())) {
            return ResponseEntity.status(403).build();
        }

        notificacaoRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    private NotificacaoResponse toResponse(Notificacao notificacao) {
        return new NotificacaoResponse(
                notificacao.getId(),
                notificacao.getTitulo(),
                notificacao.getMensagem(),
                notificacao.getTipo().toString(),
                notificacao.getLida(),
                notificacao.getDataCriacao(),
                notificacao.getDataLeitura(),
                notificacao.getLink()
        );
    }
}
