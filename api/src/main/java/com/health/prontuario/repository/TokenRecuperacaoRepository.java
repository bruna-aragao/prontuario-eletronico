package com.health.prontuario.repository;

import com.health.prontuario.model.TokenRecuperacao;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TokenRecuperacaoRepository extends JpaRepository<TokenRecuperacao, Long> {
    Optional<TokenRecuperacao> findTopByLoginAndUsadoFalseOrderByIdDesc(String login);
}
