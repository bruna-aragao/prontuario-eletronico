package com.health.prontuario.service;

import com.health.prontuario.exception.RecursoNaoEncontradoException;
import com.health.prontuario.model.Notificacao;
import com.health.prontuario.model.Notificacao.TipoNotificacao;
import com.health.prontuario.model.Usuario;
import com.health.prontuario.repository.NotificacaoRepository;
import com.health.prontuario.repository.UsuarioRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificacaoService {

    private final NotificacaoRepository repository;
    private final UsuarioRepository usuarioRepository;

    public NotificacaoService(NotificacaoRepository repository, UsuarioRepository usuarioRepository) {
        this.repository = repository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    public Notificacao criar(Usuario usuario, String titulo, TipoNotificacao tipo) {
        return criar(usuario, titulo, titulo, tipo);
    }

    @Transactional
    public Notificacao criar(Usuario usuario, String titulo, String mensagem, TipoNotificacao tipo) {
        if (usuario == null) {
            throw new IllegalArgumentException("Usuário é obrigatório");
        }
        Notificacao notif = new Notificacao(usuario, titulo, mensagem, tipo);
        return repository.save(notif);
    }

    @Transactional(readOnly = true)
    public List<Notificacao> listarPorUsuario(Long usuarioId) {
        return repository.findByUsuarioIdOrderByDataCriacaoDesc(usuarioId);
    }

    @Transactional(readOnly = true)
    public List<Notificacao> listarNaoLidasPorUsuario(Long usuarioId) {
        return repository.findByUsuarioIdAndLidaFalseOrderByDataCriacaoDesc(usuarioId);
    }

    @Transactional
    public void marcarComoLida(Long notificacaoId) {
        Notificacao notif = repository.findById(notificacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Notificação não encontrada"));
        notif.marcarComoLida();
        repository.save(notif);
    }

    @Transactional
    public void deletar(Long notificacaoId) {
        repository.deleteById(notificacaoId);
    }
}
