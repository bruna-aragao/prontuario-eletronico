package com.health.prontuario.service;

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
            // o prontuário já reserva um login (por exemplo, vindo da importação CSV)
            throw new IllegalArgumentException("Este paciente já está ligado ao login \"" + p.getUsuario() + "\". Use esse login.");
        }
        Usuario u = usuarios.save(new Usuario(login, encoder.encode(req.senha()), PerfilUsuario.PACIENTE));
        p.vincularUsuario(u.getLogin());
        pacientes.save(p);
        return UsuarioResponse.de(u, p.getId());
    }

    /** Cria uma conta de equipe (recepção ou médico). Usado só na carga inicial e em testes. */
    @Transactional
    public Usuario criarContaInterna(String login, String senha, PerfilUsuario perfil) {
        return usuarios.save(new Usuario(login, encoder.encode(senha), perfil));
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
        u.trocarSenhaHash(encoder.encode(novaSenha));
        usuarios.save(u);
    }
}
