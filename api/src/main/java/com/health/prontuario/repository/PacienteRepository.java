package com.health.prontuario.repository;

import com.health.prontuario.model.Paciente;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface PacienteRepository extends JpaRepository<Paciente, Long>, JpaSpecificationExecutor<Paciente> {
    boolean existsByUsuario(String usuario);
    Optional<Paciente> findByUsuario(String usuario);
    List<Paciente> findAllByOrderByNomeAsc();
    Page<Paciente> findAll(Pageable pageable);
}
