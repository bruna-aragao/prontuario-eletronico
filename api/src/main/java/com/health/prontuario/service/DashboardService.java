package com.health.prontuario.service;

import com.health.prontuario.dto.AgendamentoResponse;
import com.health.prontuario.dto.DashboardResumoResponse;
import com.health.prontuario.dto.DashboardResumoResponse.AlertaResumoItem;
import com.health.prontuario.dto.DashboardResumoResponse.AniversarianteItem;
import com.health.prontuario.dto.DashboardResumoResponse.SerieDiaItem;
import com.health.prontuario.dto.TriagemResponse;
import com.health.prontuario.model.Agendamento;
import com.health.prontuario.model.Alerta;
import com.health.prontuario.model.Paciente;
import com.health.prontuario.model.PerfilUsuario;
import com.health.prontuario.model.PrioridadeManchester;
import com.health.prontuario.model.StatusAgendamento;
import com.health.prontuario.model.StatusTriagem;
import com.health.prontuario.model.Usuario;
import com.health.prontuario.repository.AgendamentoRepository;
import com.health.prontuario.repository.AlertaRepository;
import com.health.prontuario.repository.PacienteRepository;
import com.health.prontuario.repository.TriagemRepository;
import com.health.prontuario.repository.UsuarioRepository;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Serviço agregador da Tela Inicial (+saúde).
 * Consolida indicadores do dia, consultas agendadas, fila de espera (Manchester),
 * série semanal, alertas clínicos e aniversariantes do mês, respeitando o isolamento por médico.
 */
@Service
public class DashboardService {

    private static final DateTimeFormatter DIA_FMT = DateTimeFormatter.ofPattern("dd/MM");

    private final AgendamentoRepository agenda;
    private final TriagemRepository triagens;
    private final AlertaRepository alertas;
    private final PacienteRepository pacientes;
    private final UsuarioRepository usuarios;

    public DashboardService(AgendamentoRepository agenda,
                            TriagemRepository triagens,
                            AlertaRepository alertas,
                            PacienteRepository pacientes,
                            UsuarioRepository usuarios) {
        this.agenda = agenda;
        this.triagens = triagens;
        this.alertas = alertas;
        this.pacientes = pacientes;
        this.usuarios = usuarios;
    }

    @Transactional(readOnly = true)
    public DashboardResumoResponse resumo(String login, boolean somenteMedico, boolean incluirAlertasClinicos) {
        LocalDate hoje = LocalDate.now();
        LocalDate fimSemana = hoje.plusDays(6);
        String loginNorm = Usuario.normalizar(login);

        Map<String, String> nomesMedicos = usuarios.findAllByOrderByLoginAsc().stream()
                .filter(u -> u.getPerfil() == PerfilUsuario.MEDICO)
                .collect(Collectors.toMap(Usuario::getLogin, Usuario::getNomeExibicao, (a, b) -> a));

        List<Agendamento> todosAgendamentos = agenda.findAllComPaciente().stream()
                .filter(a -> !somenteMedico || a.getMedicoLogin() == null || loginNorm.equals(a.getMedicoLogin()))
                .toList();

        List<AgendamentoResponse> consultasDoDia = todosAgendamentos.stream()
                .filter(a -> a.getDataHora().toLocalDate().equals(hoje))
                .sorted(Comparator.comparing(Agendamento::getDataHora))
                .map(a -> AgendamentoResponse.de(a, nomeMedico(nomesMedicos, a.getMedicoLogin())))
                .toList();

        List<AgendamentoResponse> proximosSeteDias = todosAgendamentos.stream()
                .filter(a -> a.getStatus() == StatusAgendamento.AGENDADO)
                .filter(a -> {
                    LocalDate d = a.getDataHora().toLocalDate();
                    return !d.isBefore(hoje) && !d.isAfter(fimSemana);
                })
                .sorted(Comparator.comparing(Agendamento::getDataHora))
                .map(a -> AgendamentoResponse.de(a, nomeMedico(nomesMedicos, a.getMedicoLogin())))
                .toList();

        long consultasHoje = consultasDoDia.stream()
                .filter(a -> !StatusAgendamento.CANCELADO.name().equals(a.status()))
                .count();
        long concluidasHoje = consultasDoDia.stream()
                .filter(a -> StatusAgendamento.CONCLUIDO.name().equals(a.status()))
                .count();
        long canceladasTotal = todosAgendamentos.stream()
                .filter(a -> a.getStatus() == StatusAgendamento.CANCELADO)
                .count();

        List<TriagemResponse> filaEspera = triagens.findAllComPaciente().stream()
                .filter(t -> t.getStatus() != StatusTriagem.FINALIZADO && t.getStatus() != StatusTriagem.CANCELADO)
                .filter(t -> !somenteMedico || t.getMedicoDestino() == null || loginNorm.equals(t.getMedicoDestino()))
                .sorted(Comparator
                        .comparingInt((com.health.prontuario.model.Triagem t) -> t.getPrioridade().getOrdem())
                        .thenComparing(com.health.prontuario.model.Triagem::getCriadoEm))
                .map(t -> TriagemResponse.de(t, nomeMedico(nomesMedicos, t.getMedicoDestino())))
                .toList();

        Map<String, Long> manchesterPorPrioridade = new LinkedHashMap<>();
        for (PrioridadeManchester pm : PrioridadeManchester.values()) {
            long qtd = filaEspera.stream().filter(t -> pm.name().equals(t.prioridade())).count();
            manchesterPorPrioridade.put(pm.name(), qtd);
        }

        List<SerieDiaItem> agendaSemanal = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate dia = hoje.plusDays(i);
            List<Agendamento> doDia = todosAgendamentos.stream()
                    .filter(a -> a.getDataHora().toLocalDate().equals(dia))
                    .toList();
            long totalDia = doDia.stream().filter(a -> a.getStatus() != StatusAgendamento.CANCELADO).count();
            long conclDia = doDia.stream().filter(a -> a.getStatus() == StatusAgendamento.CONCLUIDO).count();
            String rotulo = i == 0 ? "Hoje" : dia.format(DIA_FMT);
            agendaSemanal.add(new SerieDiaItem(dia.toString(), rotulo, totalDia, conclDia));
        }

        List<Alerta> todosAlertas = incluirAlertasClinicos
                ? alertas.findAllComPacienteOrderByCriadoEmDesc()
                : List.of();
        List<AlertaResumoItem> alertasRecentes = todosAlertas.stream()
                .limit(6)
                .map(a -> new AlertaResumoItem(
                        a.getId(),
                        a.getPaciente().getId(),
                        a.getPaciente().getNome(),
                        a.getRegra(),
                        a.getSeveridade().name(),
                        a.getJustificativa(),
                        a.getCriadoEm()))
                .toList();

        List<Paciente> todosPacientes = pacientes.findAll();
        int mesAtual = hoje.getMonthValue();
        List<AniversarianteItem> aniversariantesMes = todosPacientes.stream()
                .filter(p -> p.getDataNascimento() != null && p.getDataNascimento().getMonthValue() == mesAtual)
                .sorted(Comparator.comparingInt(p -> p.getDataNascimento().getDayOfMonth()))
                .limit(6)
                .map(p -> new AniversarianteItem(
                        p.getId(),
                        p.getNome(),
                        p.getDataNascimento().getDayOfMonth(),
                        Period.between(p.getDataNascimento(), hoje).getYears()))
                .toList();

        return new DashboardResumoResponse(
                consultasHoje,
                concluidasHoje,
                canceladasTotal,
                filaEspera.size(),
                todosPacientes.size(),
                todosAlertas.size(),
                consultasDoDia,
                proximosSeteDias,
                filaEspera,
                manchesterPorPrioridade,
                agendaSemanal,
                alertasRecentes,
                aniversariantesMes);
    }

    private static String nomeMedico(Map<String, String> nomesMedicos, String login) {
        if (login == null || login.isBlank()) return null;
        return nomesMedicos.getOrDefault(login.toLowerCase(Locale.ROOT), login);
    }
}
