package com.health.prontuario.service;

import com.health.prontuario.dto.AutocadastroPacienteRequest;
import com.health.prontuario.dto.MeResponse;
import com.health.prontuario.dto.PerfilUpdateRequest;
import com.health.prontuario.dto.UsuarioRequest;
import com.health.prontuario.dto.UsuarioResponse;
import com.health.prontuario.exception.RecursoNaoEncontradoException;
import com.health.prontuario.model.Paciente;
import com.health.prontuario.model.PerfilUsuario;
import com.health.prontuario.model.Usuario;
import com.health.prontuario.repository.PacienteRepository;
import com.health.prontuario.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final PacienteRepository pacientes;
    private final PasswordEncoder encoder;

    public UsuarioService(UsuarioRepository usuarios, PacienteRepository pacientes, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.pacientes = pacientes;
        this.encoder = encoder;
    }

    /** Cria a conta do paciente e a liga ao prontuário dele. */
    @Transactional
    public UsuarioResponse criarAcessoPaciente(UsuarioRequest req) {
        String login = Usuario.normalizar(req.login());
        Paciente p = pacientes.findById(req.pacienteId()).orElseThrow(
                () -> new RecursoNaoEncontradoException("Paciente " + req.pacienteId() + " não encontrado"));
        if (usuarios.existsByLogin(login)) {
            throw new IllegalArgumentException("Este login já está em uso. Escolha outro.");
        }
        if (p.getUsuario() == null) {
            if (pacientes.existsByUsuario(login)) {
                throw new IllegalArgumentException("Este login já está ligado a outro paciente. Escolha outro.");
            }
        } else if (!p.getUsuario().equals(login)) {
            throw new IllegalArgumentException("Este paciente já está ligado ao login \"" + p.getUsuario() + "\". Use esse login.");
        }
        Usuario u = usuarios.save(new Usuario(login, encoder.encode(req.senha()), PerfilUsuario.PACIENTE));
        p.vincularUsuario(u.getLogin());
        pacientes.save(p);
        return UsuarioResponse.de(u, p.getId());
    }

    /**
     * Autocadastro público exclusivo para o perfil PACIENTE.
     * Cria o prontuário inicial e a conta vinculada (nunca cria MEDICO ou RECEPCAO).
     */
    @Transactional
    public UsuarioResponse autocadastrarPaciente(AutocadastroPacienteRequest req) {
        String login = Usuario.normalizar(req.login());
        if (usuarios.existsByLogin(login) || pacientes.existsByUsuario(login)) {
            throw new IllegalArgumentException("Este login já está em uso. Escolha outro.");
        }
        // Validar senha conforme regras
        com.health.prontuario.util.ValidadorSenha.validar(req.senha());
        
        Paciente p = new Paciente(req.nome(), req.dataNascimento(), login);
        p.atualizarDadosPessoais(req.nome(), req.email(), req.telefone(), null, null);
        p = pacientes.save(p);

        Usuario u = new Usuario(login, encoder.encode(req.senha()), PerfilUsuario.PACIENTE);
        u.atualizarDadosPerfil(req.nome(), req.email(), req.telefone(), null);
        u = usuarios.save(u);

        return UsuarioResponse.de(u, p.getId());
    }

    /** Cria uma conta de equipe (recepção ou médico). Usado só na carga inicial e em testes. */
    @Transactional
    public Usuario criarContaInterna(String login, String senha, PerfilUsuario perfil) {
        return usuarios.save(new Usuario(login, encoder.encode(senha), perfil));
    }

    @Transactional(readOnly = true)
    public MeResponse perfilDe(String login) {
        Usuario u = usuarios.findByLogin(Usuario.normalizar(login))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
        Paciente p = u.getPerfil() == PerfilUsuario.PACIENTE
                ? pacientes.findByUsuario(u.getLogin()).orElse(null)
                : null;
        return montarMeResponse(u, p);
    }

    @Transactional
    public MeResponse atualizarPerfil(String login, PerfilUpdateRequest req) {
        Usuario u = usuarios.findByLogin(Usuario.normalizar(login))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
        String reg = u.getPerfil() == PerfilUsuario.MEDICO ? req.registroProfissional() : null;
        u.atualizarDadosPerfil(req.nomeExibicao(), req.email(), req.telefone(), reg);
        usuarios.save(u);

        Paciente p = u.getPerfil() == PerfilUsuario.PACIENTE
                ? pacientes.findByUsuario(u.getLogin()).orElse(null)
                : null;
        if (p != null) {
            p.atualizarDadosPessoais(req.nomeExibicao(), req.email(), req.telefone(),
                    req.contatoEmergencia(), req.endereco());
            pacientes.save(p);
        }
        return montarMeResponse(u, p);
    }

    private static MeResponse montarMeResponse(Usuario u, Paciente p) {
        return new MeResponse(
                u.getLogin(),
                u.getPerfil().name(),
                p != null ? p.getId() : null,
                p != null ? p.getNome() : u.getNomeExibicao(),
                u.getEmail() != null ? u.getEmail() : (p != null ? p.getEmail() : null),
                u.getTelefone() != null ? u.getTelefone() : (p != null ? p.getTelefone() : null),
                u.getRegistroProfissional(),
                p != null ? p.getTipoSanguineo() : null,
                p != null ? p.getAlergias() : null,
                p != null ? p.getComorbidades() : null,
                p != null ? p.getContatoEmergencia() : null,
                p != null ? p.getEndereco() : null);
    }

    @Transactional
    public void alterarSenha(String login, String senhaAtual, String novaSenha) {
        Usuario u = usuarios.findByLogin(Usuario.normalizar(login))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
        if (!encoder.matches(senhaAtual, u.getSenhaHash())) {
            throw new IllegalArgumentException("A senha atual está incorreta.");
        }
        if (encoder.matches(novaSenha, u.getSenhaHash())) {
            throw new IllegalArgumentException("A nova senha deve ser diferente da atual.");
        }
        // Validar senha conforme regras
        com.health.prontuario.util.ValidadorSenha.validar(novaSenha);
        
        u.trocarSenhaHash(encoder.encode(novaSenha));
        usuarios.save(u);
    }

    @Transactional(readOnly = true)
    public Boolean verificarSenhaAlterada(String login) {
        Usuario u = usuarios.findByLogin(Usuario.normalizar(login))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
        return u.getSenhaAlterada();
    }

    @Transactional(readOnly = true)
    public List<String> listarEspecialidades() {
        return usuarios.findAll().stream()
                .filter(u -> u.getEspecialidade() != null && !u.getEspecialidade().isBlank())
                .map(Usuario::getEspecialidade)
                .distinct()
                .toList();
    }
}
