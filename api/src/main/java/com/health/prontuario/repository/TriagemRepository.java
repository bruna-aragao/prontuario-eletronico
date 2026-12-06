package com.health.prontuario.repository;

import com.health.prontuario.model.Triagem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TriagemRepository extends JpaRepository<Triagem, Long> {
    List<Triagem> findByPacienteIdOrderByDataCriacaoDesc(Long pacienteId);
    List<Triagem> findByStatusOrderByPrioridadeDescDataCriacaoDesc(Triagem.StatusTriagem status);
    List<Triagem> findByChamadaRealizadaFalseOrderByPrioridadeDescDataCriacaoAsc();
}
