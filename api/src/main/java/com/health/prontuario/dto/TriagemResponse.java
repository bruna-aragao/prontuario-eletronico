package com.health.prontuario.dto;

import com.health.prontuario.model.Triagem;
import java.time.LocalDateTime;

public record TriagemResponse(
        Long id,
        Long pacienteId,
        String pacienteNome,
        LocalDateTime dataCriacao,
        String sintomas,
        String historicoMedicacoes,
        String alergias,
        String medicamentosEmUso,
        String prioridade,
        String status,
        String criadaPorLogin) {

    public static TriagemResponse de(Triagem t) {
        return new TriagemResponse(
                t.getId(),
                t.getPaciente().getId(),
                t.getPaciente().getNome(),
                t.getDataCriacao(),
                t.getSintomas(),
                t.getHistoricoMedicacoes(),
                t.getAlergias(),
                t.getMedicamentosEmUso(),
                t.getPrioridade().toString(),
                t.getStatus().toString(),
                t.getCriadaPor() != null ? t.getCriadaPor().getLogin() : null);
    }
}
