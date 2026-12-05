package com.health.prontuario.repository;

import com.health.prontuario.model.Agendamento;
import com.health.prontuario.model.StatusAgendamento;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgendamentoRepository extends JpaRepository<Agendamento, Long> {

    List<Agendamento> findByStatusAndDataHoraGreaterThanEqualOrderByDataHoraAsc(
            StatusAgendamento status, LocalDateTime aPartirDe);

    List<Agendamento> findByPacienteIdAndStatusAndDataHoraGreaterThanEqualOrderByDataHoraAsc(
            Long pacienteId, StatusAgendamento status, LocalDateTime aPartirDe);

    boolean existsByPacienteIdAndDataHoraAndStatus(Long pacienteId, LocalDateTime dataHora, StatusAgendamento status);

    List<Agendamento> findByStatus(StatusAgendamento status);
}
