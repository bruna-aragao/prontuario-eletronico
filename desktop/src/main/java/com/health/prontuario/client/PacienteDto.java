package com.health.prontuario.client;

import java.time.LocalDate;

public record PacienteDto(
        long id,
        String nome,
        LocalDate dataNascimento,
        String email,
        String telefone,
        String tipoSanguineo,
        String alergias,
        String comorbidades,
        String contatoEmergencia,
        String endereco) {

    public PacienteDto(long id, String nome, LocalDate dataNascimento) {
        this(id, nome, dataNascimento, null, null, null, null, null, null, null);
    }

    /** Texto mostrado nas listas de seleção. */
    @Override
    public String toString() {
        return nome + " (nº " + id + ")";
    }
}
