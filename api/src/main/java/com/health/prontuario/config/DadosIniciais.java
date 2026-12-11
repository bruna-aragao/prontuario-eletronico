package com.health.prontuario.config;

import com.health.prontuario.dto.AgendamentoRequest;
import com.health.prontuario.dto.PacienteRequest;
import com.health.prontuario.dto.PacienteResponse;
import com.health.prontuario.dto.RegistroRequest;
import com.health.prontuario.dto.SinalRequest;
import com.health.prontuario.dto.TriagemRequest;
import com.health.prontuario.integration.FonteLeituras;
import com.health.prontuario.integration.MonitorSimulado;
import com.health.prontuario.model.PrioridadeManchester;
import com.health.prontuario.model.TipoAgendamento;
import com.health.prontuario.model.TipoRegistro;
import com.health.prontuario.repository.PacienteRepository;
import com.health.prontuario.service.AgendamentoService;
import com.health.prontuario.service.PacienteService;
import com.health.prontuario.service.RegistroService;
import com.health.prontuario.service.SinalService;
import com.health.prontuario.service.TriagemService;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Carga inicial opcional (quando {@code app.seed.demo=true}) com 20 pacientes brasileiros e casos clínicos realistas,
 * além de histórico de sinais vitais (incluindo PA e IMC), exames, receitas e agendamentos.
 */
@Component
@ConditionalOnProperty(name = "app.seed.demo", havingValue = "true")
public class DadosIniciais implements CommandLineRunner {

    private static final long SEMENTE = 42L;

    /** Documento PDF mínimo válido anexado aos exames iniciais de demonstração. */
    private static final byte[] PDF_EXEMPLO = ("%PDF-1.4\n1 0 obj<</Type/Catalog>>endobj\n"
            + "trailer<</Root 1 0 R>>\n%%EOF\n").getBytes(StandardCharsets.US_ASCII);

    private static final String[] NOMES_PACIENTES = {
        "Felipe Bezerra",
        "Mariana Oliveira Santos",
        "Carlos Eduardo Almeida",
        "Ana Paula Ferreira",
        "João Pedro Nogueira",
        "Fernanda Costa Ribeiro",
        "Rafael Mendes Souza",
        "Juliana Lima Carvalho",
        "Lucas Henrique Rocha",
        "Patrícia Gomes Martins",
        "Gabriel Augusto Pereira",
        "Camila Teixeira Dias",
        "Bruno Vinícius Araújo",
        "Beatriz Nascimento Silva",
        "Rodrigo Batista Moreira",
        "Larissa Fernandes Cunha",
        "Thiago Monteiro Barros",
        "Isabela Cardoso Melo",
        "Matheus Cavalcanti Pinto",
        "Vanessa Azevedo Correia"
    };

    private final PacienteRepository repo;
    private final PacienteService pacienteService;
    private final SinalService sinalService;
    private final RegistroService registroService;
    private final AgendamentoService agendamentoService;
    private final TriagemService triagemService;

    public DadosIniciais(PacienteRepository repo, PacienteService pacienteService,
                         SinalService sinalService, RegistroService registroService,
                         AgendamentoService agendamentoService, TriagemService triagemService) {
        this.agendamentoService = agendamentoService;
        this.triagemService = triagemService;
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
        for (int i = 0; i < NOMES_PACIENTES.length; i++) {
            LocalDate nascimento = LocalDate.of(1950 + rnd.nextInt(55), 1 + rnd.nextInt(12), 1 + rnd.nextInt(28));
            pacientes.add(pacienteService.criar(montarPaciente(i, NOMES_PACIENTES[i], nascimento)));
        }

        // Mantém a sequência determinística de 100 leituras do monitor após o sorteio das datas.
        Instant inicio = Instant.now().minus(100 * 10L, ChronoUnit.MINUTES);
        FonteLeituras monitor = new MonitorSimulado(rnd, inicio, Duration.ofMinutes(10));
        for (int i = 0; i < 100; i++) {
            Long id = pacientes.get(i % 20).id();
            sinalService.registrar(id, monitor.proximaLeitura(), monitor.nome());
        }

        registrarCasosClinicosDetalhados(pacientes);
    }

    private static PacienteRequest montarPaciente(int indice, String nome, LocalDate nascimento) {
        return switch (indice) {
            case 0 -> new PacienteRequest(nome, nascimento, "felipe",
                    "felipe.bezerra@email.com", "(79) 99812-4401", "O+",
                    "Dipirona, Poeira domiciliar", "Hipertensão arterial leve",
                    "Clara Bezerra (79) 99901-1122", "Av. Beira Mar, 410 - Atalaia, Aracaju/SE",
                    null, "123.456.789-01", "700001234567890", "Masculino", "Cis", "Parda",
                    "Maria Helena Bezerra", "José Bezerra Filho", "Brasileira", "Aracaju/SE",
                    "49037-000", "Av. Beira Mar", "410", "Apto 302", "Atalaia", "Aracaju", "SE",
                    "Losartana Potássica 50mg (manhã)", false, "Nenhuma");
            case 1 -> new PacienteRequest(nome, nascimento, null,
                    "mariana.santos@email.com", "(79) 99741-8830", "A+",
                    "Penicilina, Amoxicilina", "Asma brônquica leve",
                    "Roberto Santos (79) 99855-3209", "Rua São Cristóvão, 128 - Centro, Aracaju/SE",
                    null, "234.567.890-12", "700002345678901", "Feminino", "Cis", "Branca",
                    "Sílvia Oliveira Santos", "Marcos Antônio Santos", "Brasileira", "São Cristóvão/SE",
                    "49010-380", "Rua São Cristóvão", "128", null, "Centro", "Aracaju", "SE",
                    "Budesonida 200mcg inalatória", false, "Nenhuma");
            case 2 -> new PacienteRequest(nome, nascimento, null,
                    "carlos.almeida@email.com", "(79) 99605-2190", "B-",
                    null, "Diabetes Mellitus Tipo 2",
                    "Sônia Almeida (79) 99710-4455", "Rua Lagarto, 845 - Salgado Filho, Aracaju/SE",
                    null, "345.678.901-23", "700003456789012", "Masculino", "Cis", "Preta",
                    "Antônia Almeida", "Geraldo Almeida", "Brasileira", "Lagarto/SE",
                    "49020-290", "Rua Lagarto", "845", null, "Salgado Filho", "Aracaju", "SE",
                    "Metformina 850mg (almoço e jantar)", false, "Nenhuma");
            case 3 -> new PacienteRequest(nome, nascimento, null,
                    "ana.ferreira@email.com", "(79) 99933-7741", "AB+",
                    "Contraste iodado, Frutos do mar", "Hipotireoidismo",
                    "Paulo Ferreira (79) 99124-6632", "Av. Hermes Fontes, 920 - Luzia, Aracaju/SE",
                    null, "456.789.012-34", "700004567890123", "Feminino", "Cis", "Parda",
                    "Lúcia Maria Ferreira", "Jorge Ferreira", "Brasileira", "Estância/SE",
                    "49050-000", "Av. Hermes Fontes", "920", "Sala 04", "Luzia", "Aracaju", "SE",
                    "Levotiroxina 50mcg (jejum)", false, "Nenhuma");
            case 4 -> new PacienteRequest(nome, nascimento, null,
                    "joao.nogueira@email.com", "(79) 99188-0542", "O-",
                    null, null,
                    "Lúcia Nogueira (79) 99870-9012", "Rua Propriá, 312 - Centro, Aracaju/SE",
                    null, "567.890.123-45", "700005678901234", "Masculino", "Cis", "Branca",
                    "Rita Nogueira", "Fernando Nogueira", "Brasileira", "Propriá/SE",
                    "49010-020", "Rua Propriá", "312", null, "Centro", "Aracaju", "SE",
                    null, false, "Nenhuma");
            default -> new PacienteRequest(nome, nascimento, null);
        };
    }

    private void registrarCasosClinicosDetalhados(List<PacienteResponse> pacientes) {
        Instant agora = Instant.now();

        // Caso 1: Felipe Bezerra (paciente conectado à conta felipe)
        Long felipeId = pacientes.get(0).id();
        sinalService.registrar(felipeId, new SinalRequest(76, 98, 36.6,
                agora.minus(14, ChronoUnit.DAYS), 132, 84, 79.4, 176.0), "arthur");
        sinalService.registrar(felipeId, new SinalRequest(82, 97, 36.7,
                agora.minus(7, ChronoUnit.DAYS), 138, 88, 78.8, 176.0), "arthur");
        sinalService.registrar(felipeId, new SinalRequest(74, 98, 36.5,
                agora.minus(1, ChronoUnit.DAYS), 128, 82, 78.2, 176.0), "arthur");

        registroService.criar(felipeId, new RegistroRequest(TipoRegistro.EXAME,
                "Hemograma Completo", "14.2 (sem alterações)", "g/dL",
                "Série vermelha e branca dentro dos valores de referência."), "arthur",
                "hemograma-felipe.pdf", PDF_EXEMPLO);
        registroService.criar(felipeId, new RegistroRequest(TipoRegistro.EXAME,
                "Glicemia de Jejum", "94", "mg/dL",
                "Resultado normal; manter acompanhamento semestral."), "arthur",
                "glicemia-felipe.pdf", PDF_EXEMPLO);
        registroService.criar(felipeId, new RegistroRequest(TipoRegistro.RECEITA,
                "Losartana Potássica 50mg", "Tomar 1 comprimido por via oral pela manhã, uso contínuo.", null,
                "Paciente relata boa adesão sem efeitos colaterais."), "arthur", null, null);
        registroService.criar(felipeId, new RegistroRequest(TipoRegistro.ATENDIMENTO,
                "Consulta de rotina — Clínica Geral",
                "Paciente assintomático, mantendo prática regular de caminhada.", null,
                "Avaliação clínica sigilosa: reforçar dieta hipossódica e reavaliar PA em 30 dias."), "arthur", null, null);

        // Caso 2: Mariana Oliveira Santos (alergia a Penicilina + quadro respiratório/hipertensivo)
        Long marianaId = pacientes.get(1).id();
        sinalService.registrar(marianaId, new SinalRequest(96, 91, 36.9,
                agora.minus(2, ChronoUnit.HOURS), 152, 96, 62.5, 165.0), "arthur");
        registroService.criar(marianaId, new RegistroRequest(TipoRegistro.EXAME,
                "Espirometria", "VEF1 82% do previsto", "%",
                "Obstrução leve reversível após broncodilatador."), "arthur",
                "espirometria-mariana.pdf", PDF_EXEMPLO);
        registroService.criar(marianaId, new RegistroRequest(TipoRegistro.RECEITA,
                "Budesonida 200mcg", "Inalar 1 jato a cada 12 horas por 30 dias.", null,
                "Evitar prescrição de betalactâmicos por alergia prévia."), "arthur", null, null);

        // Caso 3: Carlos Eduardo Almeida (sem alergias + acompanhamento metabólico estável)
        Long carlosId = pacientes.get(2).id();
        sinalService.registrar(carlosId, new SinalRequest(72, 98, 36.4,
                agora.minus(3, ChronoUnit.DAYS), 122, 78, 84.0, 176.0), "arthur");
        registroService.criar(carlosId, new RegistroRequest(TipoRegistro.EXAME,
                "Hemoglobina Glicada (HbA1c)", "6.4", "%",
                "Controle glicêmico adequado para a faixa etária."), "arthur",
                "hba1c-carlos.pdf", PDF_EXEMPLO);
        registroService.criar(carlosId, new RegistroRequest(TipoRegistro.RECEITA,
                "Metformina 850mg", "Tomar 1 comprimido após o almoço e jantar.", null,
                "Sem queixas gastrointestinais."), "arthur", null, null);

        // Caso 4: Ana Paula Ferreira (quadro febril com taquicardia + alergia a contraste)
        Long anaId = pacientes.get(3).id();
        sinalService.registrar(anaId, new SinalRequest(112, 96, 38.7,
                agora.minus(30, ChronoUnit.MINUTES), 118, 76, 61.0, 162.0), "arthur");
        registroService.criar(anaId, new RegistroRequest(TipoRegistro.EXAME,
                "TSH Ultrassensível", "2.4", "mUI/L",
                "Função tireoidiana compensada com dosagem atual."), "arthur",
                "tsh-anapaula.pdf", PDF_EXEMPLO);
        registroService.criar(anaId, new RegistroRequest(TipoRegistro.RECEITA,
                "Levotiroxina Sódica 50mcg", "Tomar 1 comprimido em jejum, 30 min antes do café.", null,
                "Atenção: não solicitar exame com contraste iodado."), "arthur", null, null);

        // Caso 5: João Pedro Nogueira (avaliação ortopédica sem alergias)
        Long joaoId = pacientes.get(4).id();
        sinalService.registrar(joaoId, new SinalRequest(68, 99, 36.5,
                agora.minus(5, ChronoUnit.DAYS), 116, 74, 75.0, 178.0), "arthur");

        // Agendamentos futuros separados por médico e especialidade
        LocalDateTime baseManha = LocalDateTime.now().plusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0);
        agendamentoService.criar(new AgendamentoRequest(felipeId, TipoAgendamento.CONSULTA,
                "Cardiologia — Avaliação pressórica", LocalDateTime.now().plusHours(18).withNano(0),
                "arthur", "Cardiologia"), "bruna");
        agendamentoService.criar(new AgendamentoRequest(felipeId, TipoAgendamento.EXAME,
                "Eletrocardiograma de Repouso", baseManha.plusDays(2).withHour(10),
                "arthur", "Cardiologia"), "bruna");
        agendamentoService.criar(new AgendamentoRequest(marianaId, TipoAgendamento.CONSULTA,
                "Pneumologia — Reavaliação respiratória", baseManha.plusDays(3).withHour(14),
                "dra.helena", "Pneumologia"), "bruna");
        agendamentoService.criar(new AgendamentoRequest(carlosId, TipoAgendamento.CONSULTA,
                "Endocrinologia — Controle glicêmico", baseManha.plusDays(5).withHour(11),
                "dr.carlos", "Endocrinologia"), "bruna");
        agendamentoService.criar(new AgendamentoRequest(joaoId, TipoAgendamento.CONSULTA,
                "Avaliação Clínica Geral", baseManha.plusDays(6).withHour(15),
                "arthur", "Cardiologia"), "bruna");

        // Fila inicial de pré-triagem (Protocolo de Manchester)
        triagemService.registrar(new TriagemRequest(
                felipeId, PrioridadeManchester.AMARELO,
                "Cefaleia frontal e elevação pressórica ocasional",
                "Paciente relata uso regular de Losartana 50mg.",
                "arthur", "Consultório 01 - Cardiologia",
                "138/88", 36.6, 97, 5), "bruna");
        triagemService.registrar(new TriagemRequest(
                marianaId, PrioridadeManchester.LARANJA,
                "Dispneia leve aos esforços e chiado torácico",
                "Histórico de asma e alergia grave a Penicilina.",
                "dra.helena", "Consultório 02 - Pneumologia",
                "142/90", 36.9, 92, 6), "bruna");
        triagemService.registrar(new TriagemRequest(
                carlosId, PrioridadeManchester.VERDE,
                "Retorno para conferência de exames laboratoriais (HbA1c)",
                "Jejum concluído hoje cedo.",
                "dr.carlos", "Consultório 03 - Endocrinologia",
                "124/80", 36.4, 98, 1), "bruna");
    }
}
