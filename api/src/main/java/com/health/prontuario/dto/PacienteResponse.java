package com.health.prontuario.dto;

import com.health.prontuario.model.Paciente;
import java.time.LocalDate;

public record PacienteResponse(
        Long id,
        String nome,
        LocalDate dataNascimento,
        String email,
        String telefone,
        String tipoSanguineo,
        String alergias,
        String comorbidades,
        String contatoEmergencia,
        String endereco) {

    public PacienteResponse(Long id, String nome, LocalDate dataNascimento) {
        this(id, nome, dataNascimento, null, null, null, null, null, null, null);
    }

    public static PacienteResponse de(Paciente p) {
        return new PacienteResponse(
                p.getId(), p.getNome(), p.getDataNascimento(),
                p.getEmail(), p.getTelefone(), p.getTipoSanguineo(),
                p.getAlergias(), p.getComorbidades(), p.getContatoEmergencia(), p.getEndereco());
    }
}
