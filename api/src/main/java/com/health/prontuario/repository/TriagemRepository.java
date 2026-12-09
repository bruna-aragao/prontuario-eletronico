package com.health.prontuario.repository;

import com.health.prontuario.model.Triagem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TriagemRepository extends JpaRepository<Triagem, Long> {

    @Query("select t from Triagem t join fetch t.paciente")
    List<Triagem> findAllComPaciente();

    List<Triagem> findAllByOrderByCriadoEmDesc();
}
