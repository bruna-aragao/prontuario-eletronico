package com.health.prontuario.repository;

import com.health.prontuario.model.Notificacao;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificacaoRepository extends JpaRepository<Notificacao, Long> {
    List<Notificacao> findTop50ByDestinatarioLoginOrderByCriadoEmDesc(String login);
    long countByDestinatarioLoginAndLidaFalse(String login);
    List<Notificacao> findByDestinatarioLoginAndLidaFalse(String login);
}
