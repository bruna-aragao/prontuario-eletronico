package com.health.prontuario.service;

import com.health.prontuario.exception.RecursoNaoEncontradoException;
import com.health.prontuario.model.Notificacao;
import com.health.prontuario.model.PerfilUsuario;
import com.health.prontuario.model.Usuario;
import com.health.prontuario.repository.NotificacaoRepository;
import com.health.prontuario.repository.UsuarioRepository;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificacaoService {

    private final NotificacaoRepository repo;
    private final UsuarioRepository usuarios;

    public NotificacaoService(NotificacaoRepository repo, UsuarioRepository usuarios) {
        this.repo = repo;
        this.usuarios = usuarios;
    }

    @Transactional
    public void notificarUsuario(String login, String titulo, String mensagem, String categoria, String rotaDestino) {
        if (login == null || login.isBlank()) {
            return;
        }
        repo.save(new Notificacao(login, titulo, mensagem, categoria, rotaDestino));
    }

    @Transactional
    public void notificarPerfil(PerfilUsuario perfil, String titulo, String mensagem, String categoria, String rotaDestino) {
        for (Usuario u : usuarios.findByPerfilAndAtivoTrueOrderByNomeExibicaoAsc(perfil)) {
            repo.save(new Notificacao(u.getLogin(), titulo, mensagem, categoria, rotaDestino));
        }
    }

    @Transactional(readOnly = true)
    public List<Notificacao> listar(String login) {
        return repo.findTop50ByDestinatarioLoginOrderByCriadoEmDesc(Usuario.normalizar(login));
    }

    @Transactional(readOnly = true)
    public long contarNaoLidas(String login) {
        return repo.countByDestinatarioLoginAndLidaFalse(Usuario.normalizar(login));
    }

    @Transactional
    public void marcarLida(Long id, String login) {
        Notificacao n = repo.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Notificação não encontrada"));
        if (!n.getDestinatarioLogin().equals(Usuario.normalizar(login))) {
            throw new AccessDeniedException("Você só pode atualizar suas próprias notificações.");
        }
        n.marcarLida();
        repo.save(n);
    }

    @Transactional
    public void marcarTodasLidas(String login) {
        String norm = Usuario.normalizar(login);
        List<Notificacao> pendentes = repo.findByDestinatarioLoginAndLidaFalse(norm);
        pendentes.forEach(Notificacao::marcarLida);
        repo.saveAll(pendentes);
    }
}
