package com.health.prontuario.repository;

import com.health.prontuario.model.Alerta;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertaRepository extends JpaRepository<Alerta, Long> {
    List<Alerta> findAllByOrderByCriadoEmDesc();
    List<Alerta> findByPacienteIdOrderByCriadoEmDesc(Long pacienteId);
}
