package com.health.prontuario.regra;

import com.health.prontuario.model.Severidade;

public record ResultadoAlerta(Severidade severidade, String justificativa) { }
