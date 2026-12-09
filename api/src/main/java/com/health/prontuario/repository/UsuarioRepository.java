package com.health.prontuario.repository;

import com.health.prontuario.model.PerfilUsuario;
import com.health.prontuario.model.Usuario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByLogin(String login);
    boolean existsByLogin(String login);
    List<Usuario> findByPerfilAndAtivoTrueOrderByNomeExibicaoAsc(PerfilUsuario perfil);
    List<Usuario> findAllByOrderByLoginAsc();
}
