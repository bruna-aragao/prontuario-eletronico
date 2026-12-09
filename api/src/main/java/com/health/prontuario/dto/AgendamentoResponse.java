package com.health.prontuario.dto;

import com.health.prontuario.model.Agendamento;
import java.time.LocalDateTime;

public record AgendamentoResponse(
        Long id,
        Long pacienteId,
        String pacienteNome,
        String tipo,
        String descricao,
        LocalDateTime dataHora,
        String status,
        String medicoLogin,
        String medicoNome,
        String especialidade) {

    public AgendamentoResponse(Long id, Long pacienteId, String pacienteNome, String tipo,
                               String descricao, LocalDateTime dataHora, String status) {
        this(id, pacienteId, pacienteNome, tipo, descricao, dataHora, status, null, null, null);
    }

    public static AgendamentoResponse de(Agendamento a) {
        return de(a, null);
    }

    public static AgendamentoResponse de(Agendamento a, String medicoNome) {
        return new AgendamentoResponse(
                a.getId(),
                a.getPaciente().getId(),
                a.getPaciente().getNome(),
                a.getTipo().name(),
                a.getDescricao(),
                a.getDataHora(),
                a.getStatus().name(),
                a.getMedicoLogin(),
                medicoNome,
                a.getEspecialidade());
    }
}
