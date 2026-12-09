package com.health.prontuario.dto;

import com.health.prontuario.model.Triagem;
import java.time.Instant;

public record TriagemResponse(
        Long id,
        Long pacienteId,
        String pacienteNome,
        String nomeSocial,
        String prioridade,
        String sintomas,
        String observacoes,
        String status,
        String medicoDestino,
        String medicoNome,
        String salaConsultorio,
        String pressaoReferencia,
        Double temperaturaReferencia,
        Integer saturacaoReferencia,
        Integer dorEscala,
        String registradoPor,
        Instant criadoEm,
        Instant chamadoEm,
        int quantidadeChamadas) {

    public static TriagemResponse de(Triagem t, String medicoNome) {
        return new TriagemResponse(
                t.getId(),
                t.getPaciente().getId(),
                t.getPaciente().getNome(),
                t.getPaciente().getNomeSocial(),
                t.getPrioridade().name(),
                t.getSintomas(),
                t.getObservacoes(),
                t.getStatus().name(),
                t.getMedicoDestino(),
                medicoNome,
                t.getSalaConsultorio(),
                t.getPressaoReferencia(),
                t.getTemperaturaReferencia(),
                t.getSaturacaoReferencia(),
                t.getDorEscala(),
                t.getRegistradoPor(),
                t.getCriadoEm(),
                t.getChamadoEm(),
                t.getQuantidadeChamadas());
    }
}
