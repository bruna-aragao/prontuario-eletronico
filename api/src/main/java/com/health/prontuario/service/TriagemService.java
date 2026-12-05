package com.health.prontuario.service;

import com.health.prontuario.dto.TriagemRequest;
import com.health.prontuario.dto.TriagemResponse;
import com.health.prontuario.exception.RecursoNaoEncontradoException;
import com.health.prontuario.model.Triagem;
import com.health.prontuario.model.Triagem.Prioridade;
import com.health.prontuario.model.Triagem.StatusTriagem;
import com.health.prontuario.repository.PacienteRepository;
import com.health.prontuario.repository.TriagemRepository;
import com.health.prontuario.repository.UsuarioRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TriagemService {

    private final TriagemRepository triagens;
    private final PacienteRepository pacientes;
    private final UsuarioRepository usuarios;

    public TriagemService(TriagemRepository triagens, PacienteRepository pacientes, UsuarioRepository usuarios) {
        this.triagens = triagens;
        this.pacientes = pacientes;
        this.usuarios = usuarios;
    }

    @Transactional
    public TriagemResponse criar(TriagemRequest req, String loginDoUsuario) {
        var paciente = pacientes.findById(req.pacienteId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Paciente não encontrado"));

        var usuario = usuarios.findByLogin(loginDoUsuario)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));

        Prioridade prioridade;
        try {
            prioridade = Prioridade.valueOf(req.prioridade().toUpperCase());
        } catch (IllegalArgumentException e) {
            prioridade = Prioridade.MEDIA;
        }

        Triagem t = new Triagem(paciente, req.sintomas(), prioridade, usuario);
        t.atualizarDados(req.sintomas(), req.historicoMedicacoes(), req.alergias(), req.medicamentosEmUso());

        return TriagemResponse.de(triagens.save(t));
    }

    @Transactional(readOnly = true)
    public TriagemResponse buscar(Long id) {
        Triagem t = triagens.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Triagem não encontrada"));
        return TriagemResponse.de(t);
    }

    @Transactional(readOnly = true)
    public List<TriagemResponse> listarPorPaciente(Long pacienteId) {
        return triagens.findByPacienteIdOrderByDataCriacaoDesc(pacienteId)
                .stream()
                .map(TriagemResponse::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TriagemResponse> listarAguardando() {
        return triagens.findByStatusOrderByPrioridadeDescDataCriacaoDesc(StatusTriagem.AGUARDANDO)
                .stream()
                .map(TriagemResponse::de)
                .toList();
    }

    @Transactional
    public TriagemResponse atualizarStatus(Long id, String novoStatus) {
        Triagem t = triagens.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Triagem não encontrada"));
        
        try {
            StatusTriagem status = StatusTriagem.valueOf(novoStatus.toUpperCase());
            t.atualizarStatus(status);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Status inválido: " + novoStatus);
        }

        return TriagemResponse.de(triagens.save(t));
    }
}
