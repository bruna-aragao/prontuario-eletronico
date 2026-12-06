package com.health.prontuario.service;

import com.health.prontuario.dto.AgendamentoRequest;
import com.health.prontuario.dto.AgendamentoResponse;
import com.health.prontuario.exception.RecursoNaoEncontradoException;
import com.health.prontuario.model.Agendamento;
import com.health.prontuario.model.Paciente;
import com.health.prontuario.model.StatusAgendamento;
import com.health.prontuario.repository.AgendamentoRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AgendamentoService {

    private final PacienteService pacienteService;
    private final AgendamentoRepository agenda;

    public AgendamentoService(PacienteService pacienteService, AgendamentoRepository agenda) {
        this.pacienteService = pacienteService;
        this.agenda = agenda;
    }

    @Transactional
    public AgendamentoResponse criar(AgendamentoRequest req, String autor) {
        Paciente p = pacienteService.buscar(req.pacienteId());
        if (req.dataHora().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("A data e a hora do agendamento devem ser futuras.");
        }
        if (agenda.existsByPacienteIdAndDataHoraAndStatus(p.getId(), req.dataHora(), StatusAgendamento.AGENDADO)) {
            throw new IllegalArgumentException("Este paciente já tem um agendamento neste mesmo horário.");
        }
        return AgendamentoResponse.de(agenda.save(
                new Agendamento(p, req.tipo(), req.descricao(), req.dataHora(), autor)));
    }

    /** Somente agendados e ainda por acontecer, do mais próximo ao mais distante. */
    @Transactional(readOnly = true)
    public List<AgendamentoResponse> listarFuturos(Long pacienteId) {
        LocalDateTime agora = LocalDateTime.now();
        List<Agendamento> lista = pacienteId == null
                ? agenda.findByStatusAndDataHoraGreaterThanEqualOrderByDataHoraAsc(StatusAgendamento.AGENDADO, agora)
                : agenda.findByPacienteIdAndStatusAndDataHoraGreaterThanEqualOrderByDataHoraAsc(
                        pacienteId, StatusAgendamento.AGENDADO, agora);
        return lista.stream().map(AgendamentoResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, List<AgendamentoResponse>> agruparPorEspecialidade() {
        List<Agendamento> agendamentos = agenda.findByStatus(StatusAgendamento.AGENDADO);
        return agendamentos.stream()
                .collect(Collectors.groupingBy(
                        Agendamento::getDescricao,
                        Collectors.mapping(AgendamentoResponse::de, Collectors.toList())
                ));
    }

    @Transactional(readOnly = true)
    public List<AgendamentoResponse> listarPorMedico(Long medicoId) {
        return agenda.findByMedicoId(medicoId)
                .stream()
                .map(AgendamentoResponse::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AgendamentoResponse> filtrar(Long pacienteId, String especialidade, Long medicoId, 
            String status, LocalDateTime dataInicio, LocalDateTime dataFim) {
        StatusAgendamento statusEnum = null;
        if (status != null && !status.isBlank()) {
            try {
                statusEnum = StatusAgendamento.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                // Status inválido, ignora
            }
        }
        
        return agenda.filtrar(pacienteId, especialidade, medicoId, statusEnum, dataInicio, dataFim)
                .stream()
                .map(AgendamentoResponse::de)
                .toList();
    }

    @Transactional
    public AgendamentoResponse cancelar(Long id) {
        return cancelar(id, false, null);
    }

    @Transactional
    public AgendamentoResponse cancelar(Long id, boolean somenteProprio, String login) {
        Agendamento a = agenda.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Agendamento " + id + " não encontrado"));
        if (somenteProprio && (login == null || !login.equals(a.getPaciente().getUsuario()))) {
            throw new AccessDeniedException("Você só pode cancelar seus próprios agendamentos.");
        }
        a.cancelar();
        return AgendamentoResponse.de(agenda.save(a));
    }

    @Transactional
    public AgendamentoResponse concluir(Long id) {
        Agendamento a = agenda.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Agendamento " + id + " não encontrado"));
        a.concluir();
        return AgendamentoResponse.de(agenda.save(a));
    }
}
