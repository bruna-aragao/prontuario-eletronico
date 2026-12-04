package com.health.prontuario.repository;

import com.health.prontuario.model.SinalVital;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SinalVitalRepository extends JpaRepository<SinalVital, Long> {
    List<SinalVital> findByPacienteIdOrderByMedidoEmDesc(Long pacienteId);
}
