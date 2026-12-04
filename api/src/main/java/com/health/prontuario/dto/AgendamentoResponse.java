package com.health.prontuario.dto;

import com.health.prontuario.model.Agendamento;
import java.time.LocalDateTime;

public record AgendamentoResponse(Long id, Long pacienteId, String pacienteNome, String tipo,
                                  String descricao, LocalDateTime dataHora, String status) {
    public static AgendamentoResponse de(Agendamento a) {
        return new AgendamentoResponse(a.getId(), a.getPaciente().getId(), a.getPaciente().getNome(),
                a.getTipo().name(), a.getDescricao(), a.getDataHora(), a.getStatus().name());
    }
}
