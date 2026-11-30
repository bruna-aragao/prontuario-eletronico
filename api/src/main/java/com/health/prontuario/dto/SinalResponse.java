package com.health.prontuario.dto;

import java.time.Instant;
import java.util.List;

public record SinalResponse(Long id, Long pacienteId, Instant medidoEm, List<AlertaResponse> alertas) { }
