package com.health.prontuario.client;

import java.util.List;

/** Resposta ao registrar sinais vitais: a leitura e os alertas gerados na hora. */
public record ResultadoSinal(long id, List<AlertaDto> alertas) { }
