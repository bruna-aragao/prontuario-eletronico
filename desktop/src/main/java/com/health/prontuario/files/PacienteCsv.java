package com.health.prontuario.files;

import java.time.LocalDate;

public record PacienteCsv(String nome, LocalDate nascimento, String usuario) { }
