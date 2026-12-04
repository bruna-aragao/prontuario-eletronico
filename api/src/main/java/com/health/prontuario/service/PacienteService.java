package com.health.prontuario.service;

import com.health.prontuario.dto.PacienteRequest;
import com.health.prontuario.dto.PacienteResponse;
import com.health.prontuario.exception.RecursoNaoEncontradoException;
import com.health.prontuario.model.Paciente;
import com.health.prontuario.repository.PacienteRepository;
import java.util.List;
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

    @Transactional(readOnly = true)
    public List<PacienteResponse> listar() {
        return pacientes.findAllByOrderByNomeAsc().stream().map(PacienteResponse::de).toList();
    }

    /** Id do prontuário ligado ao login do paciente, ou null se ainda não houver vínculo. */
    @Transactional(readOnly = true)
    public Long idPorUsuario(String login) {
        return pacientes.findByUsuario(login).map(Paciente::getId).orElse(null);
    }

    public Paciente buscar(Long id) {
        return pacientes.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Paciente " + id + " não encontrado"));
    }
}
