package com.health.prontuario.files;

import java.time.Instant;

/** Leitura de sinais vitais vinda do CSV. Sinal não medido fica null; medidoEm null = usar o horário do envio. */
public record LeituraCsv(long pacienteId, Integer frequencia, Integer saturacao,
                         Double temperatura, Instant medidoEm) { }
