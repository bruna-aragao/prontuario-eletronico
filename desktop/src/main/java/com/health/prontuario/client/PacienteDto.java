package com.health.prontuario.client;

import java.time.LocalDate;

public record PacienteDto(long id, String nome, LocalDate dataNascimento) {

    /** Texto mostrado nas listas de seleção. */
    @Override
    public String toString() {
        return nome + " (nº " + id + ")";
    }
}
