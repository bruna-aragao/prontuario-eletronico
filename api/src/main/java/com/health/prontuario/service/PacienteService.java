package com.health.prontuario.service;

import com.health.prontuario.dto.PacienteRequest;
import com.health.prontuario.dto.PacienteResponse;
import com.health.prontuario.exception.RecursoNaoEncontradoException;
import com.health.prontuario.model.Paciente;
import com.health.prontuario.repository.PacienteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PacienteService {

    private final PacienteRepository pacientes;

    public PacienteService(PacienteRepository pacientes) {
        this.pacientes = pacientes;
    }

    @Transactional
    public PacienteResponse criar(PacienteRequest req) {
        if (req.usuario() != null && !req.usuario().isBlank() && pacientes.existsByUsuario(req.usuario().trim())) {
            throw new IllegalArgumentException("Já existe paciente com este usuário. Escolha outro login.");
        }
        Paciente p = pacientes.save(new Paciente(req.nome(), req.dataNascimento(), req.usuario()));
        return PacienteResponse.de(p);
    }

    public Paciente buscar(Long id) {
        return pacientes.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Paciente " + id + " não encontrado"));
    }
}
