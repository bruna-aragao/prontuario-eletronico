package com.health.prontuario.client;

import java.time.Instant;

public record AlertaDto(long id, long pacienteId, String pacienteNome, String regra,
                        String severidade, String justificativa, Instant criadoEm) { }
