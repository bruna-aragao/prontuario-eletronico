package com.health.prontuario.service;

import com.health.prontuario.dto.PainelChamadaResponse;
import com.health.prontuario.dto.TriagemRequest;
import com.health.prontuario.dto.TriagemResponse;
import com.health.prontuario.exception.RecursoNaoEncontradoException;
import com.health.prontuario.model.Paciente;
import com.health.prontuario.model.PerfilUsuario;
import com.health.prontuario.model.PrioridadeManchester;
import com.health.prontuario.model.StatusTriagem;
import com.health.prontuario.model.Triagem;
import com.health.prontuario.model.Usuario;
import com.health.prontuario.repository.TriagemRepository;
import com.health.prontuario.repository.UsuarioRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Serviço de pré-triagem clínica seguindo o Protocolo de Manchester.
 * Controla a ordem de atendimento por gravidade/horário e atualiza o Painel de Chamada.
 */
@Service
public class TriagemService {

    private final TriagemRepository repo;
    private final PacienteService pacienteService;
    private final UsuarioRepository usuarios;
    private final NotificacaoService notificacoes;
    private final AuditoriaService auditoria;

    public TriagemService(TriagemRepository repo,
                          PacienteService pacienteService,
                          UsuarioRepository usuarios,
                          NotificacaoService notificacoes,
                          AuditoriaService auditoria) {
        this.repo = repo;
        this.pacienteService = pacienteService;
        this.usuarios = usuarios;
        this.notificacoes = notificacoes;
        this.auditoria = auditoria;
    }

    @Transactional
    public TriagemResponse registrar(TriagemRequest req, String autorLogin) {
        Paciente p = pacienteService.buscar(req.pacienteId());
        String medicoLogin = (req.medicoDestino() != null && !req.medicoDestino().isBlank())
                ? Usuario.normalizar(req.medicoDestino())
                : null;
        String medicoNome = null;
        String sala = req.salaConsultorio();

        if (medicoLogin != null) {
            Usuario medico = usuarios.findByLogin(medicoLogin)
                    .filter(u -> u.isAtivo() && u.getPerfil() == PerfilUsuario.MEDICO)
                    .orElseThrow(() -> new IllegalArgumentException("Médico de destino inválido ou inativo."));
            medicoNome = medico.getNomeExibicao();
            if (sala == null || sala.isBlank()) {
                sala = medico.getEspecialidade() != null
                        ? "Consultório (" + medico.getEspecialidade() + ")"
                        : "Consultório Médico";
            }
        }

        Triagem t = repo.save(new Triagem(
                p, req.prioridade(), req.sintomas(), req.observacoes(),
                medicoLogin, sala, req.pressaoReferencia(),
                req.temperaturaReferencia(), req.saturacaoReferencia(),
                req.dorEscala(), autorLogin));

        auditoria.registrar(autorLogin, "PRE_TRIAGEM",
                "Paciente #" + p.getId() + " classificado como " + t.getPrioridade().name());
        if (medicoLogin != null) {
            notificacoes.notificarUsuario(medicoLogin,
                    "Novo paciente na fila (" + t.getPrioridade().name() + ")",
                    p.getNome() + " aguardando pré-triagem: " + t.getSintomas(),
                    "TRIAGEM", "/medico");
        }
        return TriagemResponse.de(t, medicoNome);
    }

    @Transactional(readOnly = true)
    public List<TriagemResponse> listar(PrioridadeManchester prioridade,
                                        StatusTriagem status,
                                        String medicoFiltro,
                                        boolean restringirMedicoLogado,
                                        String loginMedicoLogado) {
        String filtroNorm = (medicoFiltro == null || medicoFiltro.isBlank())
                ? null : Usuario.normalizar(medicoFiltro);
        String medLogadoNorm = (loginMedicoLogado == null || loginMedicoLogado.isBlank())
                ? null : Usuario.normalizar(loginMedicoLogado);
        Map<String, String> medicos = mapaMedicos();

        Comparator<Triagem> ordenacao = Comparator
                .comparingInt((Triagem t) -> ordemStatus(t.getStatus()))
                .thenComparingInt(t -> t.getPrioridade().getOrdem())
                .thenComparing(Triagem::getCriadoEm);

        return repo.findAllComPaciente().stream()
                .filter(t -> prioridade == null || t.getPrioridade() == prioridade)
                .filter(t -> status == null || t.getStatus() == status)
                .filter(t -> filtroNorm == null || filtroNorm.equals(t.getMedicoDestino()))
                .filter(t -> !restringirMedicoLogado || medLogadoNorm == null
                        || t.getMedicoDestino() == null || medLogadoNorm.equals(t.getMedicoDestino()))
                .sorted(ordenacao)
                .map(t -> TriagemResponse.de(t, nomeMedico(medicos, t.getMedicoDestino())))
                .toList();
    }

    @Transactional(readOnly = true)
    public PainelChamadaResponse painelChamada() {
        Map<String, String> medicos = mapaMedicos();
        List<Triagem> todos = repo.findAllComPaciente();

        List<PainelChamadaResponse.PainelItem> chamadas = todos.stream()
                .filter(t -> t.getStatus() == StatusTriagem.CHAMADO || t.getStatus() == StatusTriagem.EM_ATENDIMENTO)
                .filter(t -> t.getChamadoEm() != null)
                .sorted(Comparator.comparing(Triagem::getChamadoEm).reversed())
                .limit(6)
                .map(t -> PainelChamadaResponse.PainelItem.de(t, nomeMedico(medicos, t.getMedicoDestino())))
                .toList();

        PainelChamadaResponse.PainelItem ultima = chamadas.isEmpty() ? null : chamadas.get(0);

        List<PainelChamadaResponse.PainelItem> espera = todos.stream()
                .filter(t -> t.getStatus() == StatusTriagem.AGUARDANDO)
                .sorted(Comparator.comparingInt((Triagem t) -> t.getPrioridade().getOrdem())
                        .thenComparing(Triagem::getCriadoEm))
                .limit(10)
                .map(t -> PainelChamadaResponse.PainelItem.de(t, nomeMedico(medicos, t.getMedicoDestino())))
                .toList();

        return new PainelChamadaResponse(ultima, chamadas, espera);
    }

    @Transactional
    public TriagemResponse chamar(Long id, String salaOverride, String autorLogin) {
        Triagem t = buscar(id);
        t.chamar(salaOverride);
        Triagem salvo = repo.save(t);
        auditoria.registrar(autorLogin, "CHAMADA_PAINEL",
                "Chamado paciente #" + salvo.getPaciente().getId() + " para "
                        + (salvo.getSalaConsultorio() != null ? salvo.getSalaConsultorio() : "Consultório"));

        if (salvo.getPaciente().getUsuario() != null) {
            notificacoes.notificarUsuario(salvo.getPaciente().getUsuario(),
                    "Sua vez no atendimento!",
                    "Dirija-se a " + (salvo.getSalaConsultorio() != null ? salvo.getSalaConsultorio() : "sala indicada") + ".",
                    "CHAMADA", "/paciente");
        }
        return TriagemResponse.de(salvo, nomeMedico(mapaMedicos(), salvo.getMedicoDestino()));
    }

    @Transactional
    public TriagemResponse alterarStatus(Long id, StatusTriagem novoStatus, String autorLogin) {
        Triagem t = buscar(id);
        t.alterarStatus(novoStatus);
        Triagem salvo = repo.save(t);
        auditoria.registrar(autorLogin, "STATUS_TRIAGEM",
                "Triagem #" + salvo.getId() + " alterada para " + salvo.getStatus().name());
        return TriagemResponse.de(salvo, nomeMedico(mapaMedicos(), salvo.getMedicoDestino()));
    }

    private Triagem buscar(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Triagem #" + id + " não encontrada."));
    }

    private Map<String, String> mapaMedicos() {
        return usuarios.findAllByOrderByLoginAsc().stream()
                .filter(u -> u.getPerfil() == PerfilUsuario.MEDICO)
                .collect(Collectors.toMap(Usuario::getLogin, Usuario::getNomeExibicao, (a, b) -> a));
    }

    private static String nomeMedico(Map<String, String> mapa, String login) {
        return login == null ? null : mapa.get(login);
    }

    private static int ordemStatus(StatusTriagem s) {
        return switch (s) {
            case CHAMADO -> 0;
            case EM_ATENDIMENTO -> 1;
            case AGUARDANDO -> 2;
            case FINALIZADO -> 3;
            case CANCELADO -> 4;
        };
    }
}
