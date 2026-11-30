package com.health.prontuario.dto;

import com.health.prontuario.model.Alerta;
import com.health.prontuario.model.Severidade;
import java.time.Instant;

public record AlertaResponse(Long id, Long pacienteId, String pacienteNome, String regra,
                             Severidade severidade, String justificativa, Instant criadoEm) {
    public static AlertaResponse de(Alerta a) {
        return new AlertaResponse(a.getId(), a.getPaciente().getId(), a.getPaciente().getNome(),
                a.getRegra(), a.getSeveridade(), a.getJustificativa(), a.getCriadoEm());
    }
}
