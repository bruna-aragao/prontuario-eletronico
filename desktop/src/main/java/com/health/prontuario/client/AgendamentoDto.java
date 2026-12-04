package com.health.prontuario.client;

import java.time.LocalDateTime;

/** Consulta ou exame agendado (tipo: CONSULTA ou EXAME). */
public record AgendamentoDto(long id, long pacienteId, String pacienteNome, String tipo,
                             String descricao, LocalDateTime dataHora) { }
