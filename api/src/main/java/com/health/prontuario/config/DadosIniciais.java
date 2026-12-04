package com.health.prontuario.config;

import com.health.prontuario.dto.AgendamentoRequest;
import com.health.prontuario.dto.PacienteRequest;
import com.health.prontuario.dto.PacienteResponse;
import com.health.prontuario.dto.RegistroRequest;
import com.health.prontuario.integration.FonteLeituras;
import com.health.prontuario.integration.MonitorSimulado;
import com.health.prontuario.model.TipoAgendamento;
import com.health.prontuario.model.TipoRegistro;
import com.health.prontuario.repository.PacienteRepository;
import com.health.prontuario.service.AgendamentoService;
import com.health.prontuario.service.PacienteService;
import com.health.prontuario.service.RegistroService;
import com.health.prontuario.service.SinalService;
import java.time.Duration;
import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Dados 100% fictícios (perfil dev): 20 pacientes e 100 leituras.
 * Geração reprodutível: java.util.Random com semente fixa (42).
 * Leituras geradas por integration/MonitorSimulado: FC 60-139 bpm; SpO2 88-100 %; temperatura 35,5-40,4 °C;
 * uma leitura a cada 10 min.
 */
@Component
@Profile("dev")
public class DadosIniciais implements CommandLineRunner {

    private static final long SEMENTE = 42L;

    /** PDF mínimo e fictício só para o exame de exemplo ter um arquivo anexo. */
    private static final byte[] PDF_FICTICIO = ("%PDF-1.4\n1 0 obj<</Type/Catalog>>endobj\n"
            + "trailer<</Root 1 0 R>>\n%%EOF\n(documento ficticio)").getBytes(StandardCharsets.US_ASCII);

    private final PacienteRepository repo;
    private final PacienteService pacienteService;
    private final SinalService sinalService;
    private final RegistroService registroService;
    private final AgendamentoService agendamentoService;

    public DadosIniciais(PacienteRepository repo, PacienteService pacienteService,
                         SinalService sinalService, RegistroService registroService,
                         AgendamentoService agendamentoService) {
        this.agendamentoService = agendamentoService;
        this.repo = repo;
        this.pacienteService = pacienteService;
        this.sinalService = sinalService;
        this.registroService = registroService;
    }

    @Override
    public void run(String... args) {
        if (repo.count() > 0) {
            return;
        }
        Random rnd = new Random(SEMENTE);
        List<PacienteResponse> pacientes = new ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            String usuario = (i == 1) ? "felipe" : null;   // paciente 1 é a conta felipe (ver UsuariosIniciais)
            pacientes.add(pacienteService.criar(new PacienteRequest(
                    String.format("Paciente Fictício %02d", i),
                    LocalDate.of(1950 + rnd.nextInt(55), 1 + rnd.nextInt(12), 1 + rnd.nextInt(28)),
                    usuario)));
        }
        // As leituras vêm da fonte externa (pacote integration). O mesmo Random continua a sequência
        // depois das datas de nascimento, então os valores são os mesmos de dados/leituras.csv.
        Instant inicio = Instant.now().minus(100 * 10L, ChronoUnit.MINUTES);
        FonteLeituras monitor = new MonitorSimulado(rnd, inicio, Duration.ofMinutes(10));
        for (int i = 0; i < 100; i++) {
            Long id = pacientes.get(i % 20).id();
            sinalService.registrar(id, monitor.proximaLeitura(), monitor.nome());
        }
        Long primeiro = pacientes.get(0).id();
        registroService.criar(primeiro, new RegistroRequest(TipoRegistro.EXAME, "Hemoglobina", "13.5", "g/dL",
                "Nota fictícia: resultado dentro do esperado."), "arthur",
                "hemoglobina-ficticia.pdf", PDF_FICTICIO);
        registroService.criar(primeiro, new RegistroRequest(TipoRegistro.ATENDIMENTO, "Retorno de rotina",
                "Paciente estável (dado fictício).", null, "Nota fictícia: manter acompanhamento."), "arthur", null, null);
        LocalDateTime amanha = LocalDateTime.now().plusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0);
        agendamentoService.criar(new AgendamentoRequest(pacientes.get(0).id(), TipoAgendamento.CONSULTA,
                "Clínica geral", amanha.plusDays(2)), "bruna");
        agendamentoService.criar(new AgendamentoRequest(pacientes.get(1).id(), TipoAgendamento.EXAME,
                "Hemograma", amanha.plusDays(4).withHour(8)), "bruna");
        agendamentoService.criar(new AgendamentoRequest(pacientes.get(2).id(), TipoAgendamento.CONSULTA,
                "Cardiologia", amanha.plusDays(7).withHour(14)), "arthur");
    }
}
