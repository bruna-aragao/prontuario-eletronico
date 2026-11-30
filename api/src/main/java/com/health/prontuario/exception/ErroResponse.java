package com.health.prontuario.exception;

import java.util.List;

public record ErroResponse(int status, String mensagem, List<String> detalhes) { }
