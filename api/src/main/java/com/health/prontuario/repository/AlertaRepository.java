package com.health.prontuario.repository;

import com.health.prontuario.model.Alerta;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AlertaRepository extends JpaRepository<Alerta, Long> {
    @Query("select a from Alerta a join fetch a.paciente order by a.criadoEm desc")
    List<Alerta> findAllComPacienteOrderByCriadoEmDesc();

    List<Alerta> findAllByOrderByCriadoEmDesc();
    List<Alerta> findByPacienteIdOrderByCriadoEmDesc(Long pacienteId);
}
