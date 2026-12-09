package com.health.prontuario.controller;

import com.health.prontuario.dto.AdminUsuarioRequest;
import com.health.prontuario.dto.UsuarioAdminResponse;
import com.health.prontuario.model.LogAuditoria;
import com.health.prontuario.model.PerfilUsuario;
import com.health.prontuario.model.StatusAgendamento;
import com.health.prontuario.repository.AgendamentoRepository;
import com.health.prontuario.repository.AlertaRepository;
import com.health.prontuario.repository.PacienteRepository;
import com.health.prontuario.repository.RegistroClinicoRepository;
import com.health.prontuario.repository.UsuarioRepository;
import com.health.prontuario.service.AuditoriaService;
import com.health.prontuario.service.UsuarioService;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** Painel administrativo: gerenciamento completo de usuários, auditoria LGPD e indicadores da unidade. */
@RestController
@RequestMapping("/admin")
public class AdminController {

    private final UsuarioService usuarioService;
    private final AuditoriaService auditoriaService;
    private final UsuarioRepository usuarioRepo;
    private final PacienteRepository pacienteRepo;
    private final AgendamentoRepository agendamentoRepo;
    private final AlertaRepository alertaRepo;
    private final RegistroClinicoRepository registroRepo;

    public AdminController(UsuarioService usuarioService,
                           AuditoriaService auditoriaService,
                           UsuarioRepository usuarioRepo,
                           PacienteRepository pacienteRepo,
                           AgendamentoRepository agendamentoRepo,
                           AlertaRepository alertaRepo,
                           RegistroClinicoRepository registroRepo) {
        this.usuarioService = usuarioService;
        this.auditoriaService = auditoriaService;
        this.usuarioRepo = usuarioRepo;
        this.pacienteRepo = pacienteRepo;
        this.agendamentoRepo = agendamentoRepo;
        this.alertaRepo = alertaRepo;
        this.registroRepo = registroRepo;
    }

    public record AtivoRequest(boolean ativo) { }

    public record DashboardResponse(
            long totalUsuarios,
            long totalPacientes,
            long totalMedicos,
            long totalAgendamentosAtivos,
            long totalAlertas,
            long totalRegistrosClinicos) { }

    @GetMapping("/usuarios")
    public List<UsuarioAdminResponse> listarUsuarios() {
        return usuarioService.listarTodosAdmin();
    }

    @PostMapping("/usuarios")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioAdminResponse criarUsuario(@Valid @RequestBody AdminUsuarioRequest req, Authentication auth) {
        return usuarioService.criarUsuarioAdmin(req, auth.getName());
    }

    @PatchMapping("/usuarios/{id}/ativo")
    public UsuarioAdminResponse alterarAtivo(@PathVariable Long id,
                                             @RequestBody AtivoRequest req,
                                             Authentication auth) {
        return usuarioService.alterarAtivoAdmin(id, req.ativo(), auth.getName());
    }

    @PostMapping("/usuarios/{id}/reset-senha")
    public Map<String, String> resetarSenha(@PathVariable Long id, Authentication auth) {
        String temp = usuarioService.resetarSenhaAdmin(id, auth.getName());
        return Map.of(
                "senhaTemporaria", temp,
                "mensagem", "Senha temporária gerada com sucesso. O usuário deverá alterá-la no próximo login.");
    }

    @GetMapping("/auditoria")
    public List<LogAuditoria> listarAuditoria() {
        return auditoriaService.listarRecentes();
    }

    @GetMapping("/dashboard")
    public DashboardResponse dashboard() {
        long medicos = usuarioRepo.findByPerfilAndAtivoTrueOrderByNomeExibicaoAsc(PerfilUsuario.MEDICO).size();
        long agendamentosAtivos = agendamentoRepo
                .findByStatusAndDataHoraGreaterThanEqualOrderByDataHoraAsc(
                        StatusAgendamento.AGENDADO, LocalDateTime.now())
                .size();
        return new DashboardResponse(
                usuarioRepo.count(),
                pacienteRepo.count(),
                medicos,
                agendamentosAtivos,
                alertaRepo.count(),
                registroRepo.count());
    }
}
