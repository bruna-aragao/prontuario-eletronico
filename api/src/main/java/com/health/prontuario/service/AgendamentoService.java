package com.health.prontuario.service;

import com.health.prontuario.dto.AgendamentoRequest;
import com.health.prontuario.dto.AgendamentoResponse;
import com.health.prontuario.exception.RecursoNaoEncontradoException;
import com.health.prontuario.model.Agendamento;
import com.health.prontuario.model.Paciente;
import com.health.prontuario.model.PerfilUsuario;
import com.health.prontuario.model.StatusAgendamento;
import com.health.prontuario.model.TipoAgendamento;
import com.health.prontuario.model.Usuario;
import com.health.prontuario.repository.AgendamentoRepository;
import com.health.prontuario.repository.UsuarioRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Serviço que gerencia consultas e exames agendados.
 * Separa a fila por médico logado, bloqueia agendamentos no passado e envia
 * notificações automáticas quando há marcação ou cancelamento.
 */
@Service
public class AgendamentoService {

    private static final DateTimeFormatter DATA_FMT = DateTimeFormatter.ofPattern("dd/MM 'às' HH:mm");

    private final PacienteService pacienteService;
    private final AgendamentoRepository agenda;
    private final UsuarioRepository usuarios;
    private final NotificacaoService notificacoes;

    public AgendamentoService(PacienteService pacienteService,
                              AgendamentoRepository agenda,
                              UsuarioRepository usuarios,
                              NotificacaoService notificacoes) {
        this.pacienteService = pacienteService;
        this.agenda = agenda;
        this.usuarios = usuarios;
        this.notificacoes = notificacoes;
    }

    @Transactional
    public AgendamentoResponse criar(AgendamentoRequest req, String autor) {
        Paciente p = pacienteService.buscar(req.pacienteId());
        if (req.dataHora().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("A data e a hora do agendamento devem ser futuras.");
        }
        if (agenda.existsByPacienteIdAndDataHoraAndStatus(p.getId(), req.dataHora(), StatusAgendamento.AGENDADO)) {
            throw new IllegalArgumentException("Este paciente já tem um agendamento neste mesmo horário.");
        }

        String medicoLogin = (req.medicoLogin() != null && !req.medicoLogin().isBlank())
                ? Usuario.normalizar(req.medicoLogin())
                : null;
        String medicoNome = null;
        String especialidade = (req.especialidade() != null && !req.especialidade().isBlank())
                ? req.especialidade().trim()
                : null;

        if (medicoLogin != null) {
            Usuario medico = usuarios.findByLogin(medicoLogin)
                    .filter(u -> u.isAtivo() && u.getPerfil() == PerfilUsuario.MEDICO)
                    .orElseThrow(() -> new IllegalArgumentException("Médico informado não encontrado ou inativo."));
            medicoNome = medico.getNomeExibicao();
            if (especialidade == null) {
                especialidade = medico.getEspecialidade();
            }
        }

        Agendamento salvo = agenda.save(new Agendamento(
                p, req.tipo(), req.descricao(), req.dataHora(), autor, medicoLogin, especialidade));

        if (medicoLogin != null && !medicoLogin.equalsIgnoreCase(autor)) {
            notificacoes.notificarUsuario(
                    medicoLogin,
                    "Novo agendamento na sua agenda",
                    p.getNome() + " — " + salvo.getDescricao() + " em " + salvo.getDataHora().format(DATA_FMT),
                    "AGENDA",
                    "/medico");
        }
        if (p.getUsuario() != null && !p.getUsuario().equalsIgnoreCase(autor)) {
            notificacoes.notificarUsuario(
                    p.getUsuario(),
                    "Consulta/Exame agendado",
                    salvo.getDescricao() + " marcado para " + salvo.getDataHora().format(DATA_FMT),
                    "AGENDA",
                    "/paciente");
        }
        return AgendamentoResponse.de(salvo, medicoNome);
    }

    /** Mantido para compatibilidade com chamadas legadas: futuros com status AGENDADO. */
    @Transactional(readOnly = true)
    public List<AgendamentoResponse> listarFuturos(Long pacienteId) {
        return listarFiltrado(pacienteId, null, null, null, null, null, null, false, null);
    }

    @Transactional(readOnly = true)
    public List<AgendamentoResponse> listarFiltrado(Long pacienteId,
                                                    String medicoFiltro,
                                                    String especialidade,
                                                    LocalDate dataInicio,
                                                    LocalDate dataFim,
                                                    StatusAgendamento status,
                                                    TipoAgendamento tipo,
                                                    boolean restringirMedicoLogado,
                                                    String loginMedicoLogado) {
        return listarFiltrado(pacienteId, medicoFiltro, especialidade, dataInicio, dataFim,
                status, tipo, restringirMedicoLogado, loginMedicoLogado, false);
    }

    @Transactional(readOnly = true)
    public List<AgendamentoResponse> listarFiltrado(Long pacienteId,
                                                    String medicoFiltro,
                                                    String especialidade,
                                                    LocalDate dataInicio,
                                                    LocalDate dataFim,
                                                    StatusAgendamento status,
                                                    TipoAgendamento tipo,
                                                    boolean restringirMedicoLogado,
                                                    String loginMedicoLogado,
                                                    boolean incluirTodos) {
        boolean usarJanelaFuturaPadrao = (!incluirTodos && status == null && dataInicio == null && dataFim == null);
        LocalDateTime agora = LocalDateTime.now();
        String medFiltroNorm = (medicoFiltro == null || medicoFiltro.isBlank())
                ? null : Usuario.normalizar(medicoFiltro);
        String medLogadoNorm = (loginMedicoLogado == null || loginMedicoLogado.isBlank())
                ? null : Usuario.normalizar(loginMedicoLogado);
        String espFiltro = (especialidade == null || especialidade.isBlank())
                ? null : especialidade.trim().toLowerCase(Locale.ROOT);

        Map<String, String> nomesMedicos = usuarios.findAllByOrderByLoginAsc().stream()
                .filter(u -> u.getPerfil() == PerfilUsuario.MEDICO)
                .collect(Collectors.toMap(Usuario::getLogin, Usuario::getNomeExibicao, (a, b) -> a));

        return agenda.findAllComPaciente().stream()
                .filter(a -> pacienteId == null || a.getPaciente().getId().equals(pacienteId))
                .filter(a -> status != null ? a.getStatus() == status
                        : (!usarJanelaFuturaPadrao || a.getStatus() == StatusAgendamento.AGENDADO))
                .filter(a -> !usarJanelaFuturaPadrao || !a.getDataHora().isBefore(agora))
                .filter(a -> dataInicio == null || !a.getDataHora().isBefore(dataInicio.atStartOfDay()))
                .filter(a -> dataFim == null || !a.getDataHora().isAfter(dataFim.atTime(LocalTime.MAX)))
                .filter(a -> tipo == null || a.getTipo() == tipo)
                .filter(a -> medFiltroNorm == null || medFiltroNorm.equals(a.getMedicoLogin()))
                .filter(a -> !restringirMedicoLogado || medLogadoNorm == null
                        || a.getMedicoLogin() == null || medLogadoNorm.equals(a.getMedicoLogin()))
                .filter(a -> espFiltro == null
                        || (a.getEspecialidade() != null && a.getEspecialidade().toLowerCase(Locale.ROOT).contains(espFiltro))
                        || a.getDescricao().toLowerCase(Locale.ROOT).contains(espFiltro))
                .sorted(Comparator.comparing(Agendamento::getDataHora))
                .map(a -> AgendamentoResponse.de(a,
                        a.getMedicoLogin() == null ? null : nomesMedicos.get(a.getMedicoLogin())))
                .toList();
    }

    @Transactional
    public AgendamentoResponse cancelar(Long id) {
        return cancelar(id, false, null);
    }

    @Transactional
    public AgendamentoResponse cancelar(Long id, boolean somenteProprio, String login) {
        Agendamento a = agenda.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Agendamento " + id + " não encontrado"));
        if (somenteProprio && (login == null || !login.equals(a.getPaciente().getUsuario()))) {
            throw new AccessDeniedException("Você só pode cancelar seus próprios agendamentos.");
        }
        a.cancelar();
        Agendamento salvo = agenda.save(a);
        if (!somenteProprio && a.getPaciente().getUsuario() != null) {
            notificacoes.notificarUsuario(a.getPaciente().getUsuario(), "Agendamento cancelado",
                    a.getDescricao() + " (" + a.getDataHora().format(DATA_FMT) + ") foi cancelado.",
                    "AGENDA", "/paciente");
        } else if (a.getMedicoLogin() != null) {
            notificacoes.notificarUsuario(a.getMedicoLogin(), "Agendamento cancelado pelo paciente",
                    a.getPaciente().getNome() + " cancelou " + a.getDescricao(),
                    "AGENDA", "/medico");
        }
        return AgendamentoResponse.de(salvo);
    }

    @Transactional
    public AgendamentoResponse concluir(Long id) {
        Agendamento a = agenda.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Agendamento " + id + " não encontrado"));
        a.concluir();
        Agendamento salvo = agenda.save(a);
        if (a.getPaciente().getUsuario() != null) {
            notificacoes.notificarUsuario(a.getPaciente().getUsuario(), "Atendimento concluído",
                    "Seu agendamento \"" + a.getDescricao() + "\" foi marcado como concluído.",
                    "AGENDA", "/paciente");
        }
        return AgendamentoResponse.de(salvo);
    }
}
