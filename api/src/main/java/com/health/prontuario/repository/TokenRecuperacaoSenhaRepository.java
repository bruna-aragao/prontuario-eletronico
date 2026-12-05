package com.health.prontuario.repository;

import com.health.prontuario.model.TokenRecuperacaoSenha;
import com.health.prontuario.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TokenRecuperacaoSenhaRepository extends JpaRepository<TokenRecuperacaoSenha, Long> {

    Optional<TokenRecuperacaoSenha> findByToken(String token);

    Optional<TokenRecuperacaoSenha> findByUsuarioAndUtilizadoFalse(Usuario usuario);
}
