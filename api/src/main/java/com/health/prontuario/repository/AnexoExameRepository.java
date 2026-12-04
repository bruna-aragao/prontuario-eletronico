package com.health.prontuario.repository;

import com.health.prontuario.model.AnexoExame;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnexoExameRepository extends JpaRepository<AnexoExame, Long> {
    Optional<AnexoExame> findByExameId(Long exameId);
}
