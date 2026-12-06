package com.health.prontuario.repository;

import com.health.prontuario.model.Notificacao;
import com.health.prontuario.model.Usuario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificacaoRepository extends JpaRepository<Notificacao, Long> {

    Page<Notificacao> findByUsuarioOrderByDataCriacaoDesc(Usuario usuario, Pageable pageable);

    List<Notificacao> findByUsuarioAndLidaFalseOrderByDataCriacaoDesc(Usuario usuario);

    List<Notificacao> findByUsuarioIdOrderByDataCriacaoDesc(Long usuarioId);

    List<Notificacao> findByUsuarioIdAndLidaFalseOrderByDataCriacaoDesc(Long usuarioId);

    long countByUsuarioAndLidaFalse(Usuario usuario);

    @Query("SELECT n FROM Notificacao n WHERE n.usuario = :usuario ORDER BY n.dataCriacao DESC")
    List<Notificacao> findRecentByUsuario(Usuario usuario, Pageable pageable);
}
