package com.health.prontuario.config;

import com.health.prontuario.model.PerfilUsuario;
import com.health.prontuario.repository.UsuarioRepository;
import com.health.prontuario.service.UsuarioService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Contas da equipe criadas na primeira execução (tabela vazia), em qualquer perfil do Spring:
 * bruna (RECEPCAO), arthur (MEDICO) e felipe (PACIENTE).
 * A senha inicial vem de app.usuarios.senha-inicial (variável SENHA_INICIAL); cada pessoa
 * pode trocá-la depois pelo menu Sessão > Alterar senha. O banco guarda só o hash BCrypt.
 */
@Component
@Order(1)
public class UsuariosIniciais implements CommandLineRunner {

    private final UsuarioRepository repo;
    private final UsuarioService service;
    private final String senhaInicial;

    public UsuariosIniciais(UsuarioRepository repo, UsuarioService service,
                            @Value("${app.usuarios.senha-inicial}") String senhaInicial) {
        this.repo = repo;
        this.service = service;
        this.senhaInicial = senhaInicial;
    }

    @Override
    public void run(String... args) {
        if (repo.count() > 0) {
            return;
        }
        service.criarContaInterna("admin", senhaInicial, PerfilUsuario.ADMIN,
                "Administrador do Sistema", "TI-001", "Gestão e TI");
        service.criarContaInterna("bruna", senhaInicial, PerfilUsuario.RECEPCAO,
                "Bruna Aragão", "REC-01", "Recepção");
        service.criarContaInterna("arthur", senhaInicial, PerfilUsuario.MEDICO,
                "Dr. Arthur Silva", "CRM-SE 4102", "Cardiologia");
        service.criarContaInterna("dra.helena", senhaInicial, PerfilUsuario.MEDICO,
                "Dra. Helena Costa", "CRM-SE 5289", "Pneumologia");
        service.criarContaInterna("dr.carlos", senhaInicial, PerfilUsuario.MEDICO,
                "Dr. Carlos Mendes", "CRM-SE 3814", "Endocrinologia");
        service.criarContaInterna("felipe", senhaInicial, PerfilUsuario.PACIENTE,
                "Felipe Bezerra", null, null);
    }
}
