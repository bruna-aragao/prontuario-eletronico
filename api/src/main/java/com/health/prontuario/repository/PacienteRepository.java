package com.health.prontuario.repository;

import com.health.prontuario.model.Paciente;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PacienteRepository extends JpaRepository<Paciente, Long> {
    boolean existsByUsuario(String usuario);
    Optional<Paciente> findByUsuario(String usuario);
    List<Paciente> findAllByOrderByNomeAsc();
}
