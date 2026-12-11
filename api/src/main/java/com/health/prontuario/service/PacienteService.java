package com.health.prontuario.service;

import com.health.prontuario.dto.DadosClinicosRequest;
import com.health.prontuario.dto.PacienteRequest;
import com.health.prontuario.dto.PacienteResponse;
import com.health.prontuario.exception.RecursoNaoEncontradoException;
import com.health.prontuario.model.Paciente;
import com.health.prontuario.model.PerfilUsuario;
import com.health.prontuario.model.Usuario;
import com.health.prontuario.repository.PacienteRepository;
import com.health.prontuario.repository.UsuarioRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Serviço de cadastro, consulta e atualização de pacientes no padrão SUS.
 * Controla o vínculo seguro entre o prontuário do paciente e seu login de acesso,
 * além de registrar eventos de criação e alteração para auditoria.
 */
@Service
public class PacienteService {

    private final PacienteRepository pacientes;
    private final UsuarioRepository usuarios;
    private final AuditoriaService auditoria;

    public PacienteService(PacienteRepository pacientes, UsuarioRepository usuarios, AuditoriaService auditoria) {
        this.pacientes = pacientes;
        this.usuarios = usuarios;
        this.auditoria = auditoria;
    }

    @Transactional
    public PacienteResponse criar(PacienteRequest req) {
        return criar(req, "sistema");
    }

    @Transactional
    public PacienteResponse criar(PacienteRequest req, String autorLogin) {
        String loginVinculo = null;
        if (req.usuario() != null && !req.usuario().isBlank()) {
            loginVinculo = Usuario.normalizar(req.usuario());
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
        aplicarCamposCadastro(p, req);
        p = pacientes.save(p);
        auditoria.registrar(autorLogin, "CRIACAO_PACIENTE", "Paciente #" + p.getId() + " (" + p.getNome() + ")");
        return PacienteResponse.de(p);
    }

    @Transactional
    public PacienteResponse atualizarCompleto(Long id, PacienteRequest req, String autorLogin) {
        Paciente p = buscar(id);
        p.atualizarDataNascimento(req.dataNascimento());
        aplicarCamposCadastro(p, req);
        p = pacientes.save(p);
        auditoria.registrar(autorLogin, "EDICAO_PACIENTE", "Cadastro SUS atualizado para paciente #" + p.getId());
        return PacienteResponse.de(p);
    }

    @Transactional(readOnly = true)
    public List<PacienteResponse> listar() {
        return listar(null);
    }

    @Transactional(readOnly = true)
    public List<PacienteResponse> listar(String busca) {
        List<Paciente> lista = pacientes.findAllByOrderByNomeAsc();
        if (busca == null || busca.isBlank()) {
            return lista.stream().map(PacienteResponse::de).toList();
        }
        String termo = busca.trim().toLowerCase(Locale.ROOT);
        return lista.stream()
                .filter(p -> contem(p.getNome(), termo)
                        || contem(p.getNomeSocial(), termo)
                        || contem(p.getCpf(), termo)
                        || contem(p.getCns(), termo)
                        || contem(p.getTelefone(), termo)
                        || contem(p.getEmail(), termo))
                .map(PacienteResponse::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public PacienteResponse buscarVisao(Long id, boolean equipe, String login) {
        Paciente p = buscar(id);
        if (!equipe && !login.equals(p.getUsuario())) {
            throw new AccessDeniedException("Acesso restrito aos próprios dados cadastrais");
        }
        auditoria.registrar(login, "VISUALIZACAO_PACIENTE", "Acesso ao cadastro do paciente #" + p.getId());
        return PacienteResponse.de(p);
    }

    @Transactional
    public PacienteResponse atualizarDadosClinicos(Long id, DadosClinicosRequest req) {
        Paciente p = buscar(id);
        p.atualizarDadosClinicos(req.tipoSanguineo(), req.alergias(), req.comorbidades());
        return PacienteResponse.de(pacientes.save(p));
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

    private static void aplicarCamposCadastro(Paciente p, PacienteRequest req) {
        String enderecoComposto = montarEnderecoComposto(req);
        p.atualizarDadosPessoais(req.nome(), req.email(), req.telefone(), req.contatoEmergencia(), enderecoComposto);
        p.atualizarDadosClinicos(req.tipoSanguineo(), req.alergias(), req.comorbidades());
        p.atualizarDadosSus(req.nomeSocial(), req.cpf(), req.cns(), req.sexoBiologico(),
                req.identidadeGenero(), req.racaCor(), req.nomeMae(), req.nomePai(),
                req.nacionalidade(), req.naturalidade(), req.cep(), req.logradouro(),
                req.numero(), req.complemento(), req.bairro(), req.municipio(), req.uf(),
                req.medicamentosUsoContinuo(), req.gestante(), req.deficiencia());
    }

    private static String montarEnderecoComposto(PacienteRequest req) {
        if (req.endereco() != null && !req.endereco().isBlank()) {
            return req.endereco().trim();
        }
        if (req.logradouro() == null || req.logradouro().isBlank()) {
            return null;
        }
        StringBuilder sb = new StringBuilder(req.logradouro().trim());
        if (req.numero() != null && !req.numero().isBlank()) {
            sb.append(", ").append(req.numero().trim());
        }
        if (req.bairro() != null && !req.bairro().isBlank()) {
            sb.append(" - ").append(req.bairro().trim());
        }
        if (req.municipio() != null && !req.municipio().isBlank()) {
            sb.append(", ").append(req.municipio().trim());
            if (req.uf() != null && !req.uf().isBlank()) {
                sb.append("/").append(req.uf().trim().toUpperCase(Locale.ROOT));
            }
        }
        return sb.toString();
    }

    private static boolean contem(String campo, String termo) {
        return campo != null && campo.toLowerCase(Locale.ROOT).contains(termo);
    }
}
