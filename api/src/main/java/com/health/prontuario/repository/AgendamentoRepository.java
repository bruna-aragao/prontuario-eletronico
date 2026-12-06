package com.health.prontuario.repository;

import com.health.prontuario.model.Agendamento;
import com.health.prontuario.model.StatusAgendamento;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AgendamentoRepository extends JpaRepository<Agendamento, Long> {

    List<Agendamento> findByStatusAndDataHoraGreaterThanEqualOrderByDataHoraAsc(
            StatusAgendamento status, LocalDateTime aPartirDe);

    List<Agendamento> findByPacienteIdAndStatusAndDataHoraGreaterThanEqualOrderByDataHoraAsc(
            Long pacienteId, StatusAgendamento status, LocalDateTime aPartirDe);

    boolean existsByPacienteIdAndDataHoraAndStatus(Long pacienteId, LocalDateTime dataHora, StatusAgendamento status);

    List<Agendamento> findByStatus(StatusAgendamento status);

    List<Agendamento> findByEspecialidade(String especialidade);

    List<Agendamento> findByMedicoId(Long medicoId);

    List<Agendamento> findByDataHoraBetween(LocalDateTime inicio, LocalDateTime fim);

    @Query("SELECT a FROM Agendamento a WHERE " +
           "(:pacienteId IS NULL OR a.paciente.id = :pacienteId) AND " +
           "(:especialidade IS NULL OR a.especialidade = :especialidade) AND " +
           "(:medicoId IS NULL OR a.medico.id = :medicoId) AND " +
           "(:status IS NULL OR a.status = :status) AND " +
           "(:dataInicio IS NULL OR a.dataHora >= :dataInicio) AND " +
           "(:dataFim IS NULL OR a.dataHora <= :dataFim) " +
           "ORDER BY a.dataHora ASC")
    List<Agendamento> filtrar(
            @Param("pacienteId") Long pacienteId,
            @Param("especialidade") String especialidade,
            @Param("medicoId") Long medicoId,
            @Param("status") StatusAgendamento status,
            @Param("dataInicio") LocalDateTime dataInicio,
            @Param("dataFim") LocalDateTime dataFim
    );
}
