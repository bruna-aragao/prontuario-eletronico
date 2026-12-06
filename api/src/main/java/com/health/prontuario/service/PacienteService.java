package com.health.prontuario.service;

import com.health.prontuario.dto.DadosClinicosRequest;
import com.health.prontuario.dto.PacienteRequest;
import com.health.prontuario.dto.PacienteResponse;
import com.health.prontuario.exception.RecursoNaoEncontradoException;
import com.health.prontuario.model.Paciente;
import com.health.prontuario.model.PerfilUsuario;
import com.health.prontuario.repository.PacienteRepository;
import com.health.prontuario.repository.PacienteSpecification;
import com.health.prontuario.repository.UsuarioRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PacienteService {

    private final PacienteRepository pacientes;
    private final UsuarioRepository usuarios;

    public PacienteService(PacienteRepository pacientes, UsuarioRepository usuarios) {
        this.pacientes = pacientes;
        this.usuarios = usuarios;
    }

    @Transactional
    public PacienteResponse criar(PacienteRequest req) {
        String loginVinculo = null;
        if (req.usuario() != null && !req.usuario().isBlank()) {
            loginVinculo = com.health.prontuario.model.Usuario.normalizar(req.usuario());
            var existente = usuarios.findByLogin(loginVinculo);
            if (existente.isPresent() && existente.get().getPerfil() != PerfilUsuario.PACIENTE) {
                throw new IllegalArgumentException(
                        "Este login pertence a um colaborador da equipe e não pode ser vinculado a um paciente.");
            }
            if (pacientes.existsByUsuario(loginVinculo)) {
                throw new IllegalArgumentException("Já existe paciente com este usuário. Escolha outro login.");
            }
        }
        Paciente p = new Paciente(req.nome(), req.dataNascimento(), loginVinculo);
        p.atualizarDadosPessoais(req.nome(), req.email(), req.telefone(), req.contatoEmergencia(), 
                                 req.endereco(), req.cpf(), req.susNumero(), req.numero(), 
                                 req.complemento(), req.cidade(), req.estado(), req.cep());
        p.atualizarDadosClinicos(req.tipoSanguineo(), req.alergias(), req.comorbidades());
        return PacienteResponse.de(pacientes.save(p));
    }

    @Transactional(readOnly = true)
    public List<PacienteResponse> listar() {
        return pacientes.findAllByOrderByNomeAsc().stream().map(PacienteResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public Page<PacienteResponse> listarPaginado(Pageable pageable) {
        return pacientes.findAll(pageable).map(PacienteResponse::de);
    }

    @Transactional(readOnly = true)
    public List<PacienteResponse> buscarComFiltros(String nome, String cpf, String susNumero,
                                                   LocalDate dataNascimentoInicio,
                                                   LocalDate dataNascimentoFim,
                                                   String cidade, String estado,
                                                   String telefone, String email) {
        Specification<Paciente> spec = Specification
                .where(PacienteSpecification.comNome(nome))
                .and(PacienteSpecification.comCpf(cpf))
                .and(PacienteSpecification.comSus(susNumero))
                .and(PacienteSpecification.comDataNascimentoEntre(dataNascimentoInicio, dataNascimentoFim))
                .and(PacienteSpecification.comCidade(cidade))
                .and(PacienteSpecification.comEstado(estado))
                .and(PacienteSpecification.comTelefone(telefone))
                .and(PacienteSpecification.comEmail(email));

        return pacientes.findAll(spec).stream().map(PacienteResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public PacienteResponse buscarVisao(Long id, boolean equipe, String login) {
        Paciente p = buscar(id);
        if (!equipe && !login.equals(p.getUsuario())) {
            throw new AccessDeniedException("Acesso restrito aos próprios dados cadastrais");
        }
        return PacienteResponse.de(p);
    }

    @Transactional
    public PacienteResponse atualizarDadosClinicos(Long id, DadosClinicosRequest req) {
        Paciente p = buscar(id);
        p.atualizarDadosClinicos(req.tipoSanguineo(), req.alergias(), req.comorbidades());
        return PacienteResponse.de(pacientes.save(p));
    }

    @Transactional
    public PacienteResponse atualizar(Long id, PacienteRequest req, String loginAutenticado) {
        Paciente p = buscar(id);
        // Verificar permissão: apenas o próprio paciente ou equipe pode atualizar
        if (!loginAutenticado.equals(p.getUsuario()) && 
            usuarios.findByLogin(loginAutenticado).map(u -> u.getPerfil() != PerfilUsuario.PACIENTE).orElse(true)) {
            throw new AccessDeniedException("Você não tem permissão para atualizar este paciente");
        }
        p.atualizarDadosPessoais(req.nome(), req.email(), req.telefone(), req.contatoEmergencia(),
                                 req.endereco(), req.cpf(), req.susNumero(), req.numero(),
                                 req.complemento(), req.cidade(), req.estado(), req.cep());
        p.atualizarDadosClinicos(req.tipoSanguineo(), req.alergias(), req.comorbidades());
        return PacienteResponse.de(pacientes.save(p));
    }

    @Transactional(readOnly = true)
    public PacienteResponse buscarCompleto(Long id, String loginAutenticado) {
        Paciente p = buscar(id);
        // Verificar permissão
        if (!loginAutenticado.equals(p.getUsuario()) && 
            usuarios.findByLogin(loginAutenticado).map(u -> u.getPerfil() == PerfilUsuario.PACIENTE).orElse(false)) {
            throw new AccessDeniedException("Você só pode visualizar seus próprios dados completos");
        }
        // Retornar dados completos (mesmo DTO mas com todos os campos preenchidos)
        return PacienteResponse.de(p);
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
