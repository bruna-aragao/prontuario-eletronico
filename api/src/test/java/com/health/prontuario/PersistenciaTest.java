package com.health.prontuario;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.health.prontuario.dto.AgendamentoRequest;
import com.health.prontuario.dto.AgendamentoResponse;
import com.health.prontuario.dto.AlertaResponse;
import com.health.prontuario.dto.PacienteRequest;
import com.health.prontuario.dto.PacienteResponse;
import com.health.prontuario.dto.RegistroRequest;
import com.health.prontuario.dto.RegistroResponse;
import com.health.prontuario.dto.SinalRequest;
import com.health.prontuario.dto.SinalResponse;
import com.health.prontuario.dto.UsuarioRequest;
import com.health.prontuario.model.Severidade;
import com.health.prontuario.model.TipoAgendamento;
import com.health.prontuario.model.TipoRegistro;
import com.health.prontuario.repository.PacienteRepository;
import com.health.prontuario.repository.UsuarioRepository;
import com.health.prontuario.service.AgendamentoService;
import com.health.prontuario.service.AlertaService;
import com.health.prontuario.service.PacienteService;
import com.health.prontuario.service.RegistroService;
import com.health.prontuario.service.SinalService;
import com.health.prontuario.service.UsuarioService;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Teste de persistência: os dados sobrevivem quando a aplicação é desligada e ligada de novo?
 *
 * <p>Diferente dos outros testes (H2 em memória, que some ao fim), aqui cada teste sobe a API
 * inteira apontando para um banco H2 <b>em arquivo</b> numa pasta temporária, grava dados,
 * <b>fecha a aplicação</b> e sobe outra vez sobre o mesmo arquivo. É o mesmo que acontece com o
 * PostgreSQL ao reiniciar a API; o H2 em arquivo é usado só para o teste rodar sem Docker.
 *
 * <p>Três cenários: normal (tudo volta igual), limite (reiniciar várias vezes não duplica a carga
 * inicial nem os dados) e falha (subir com outra CRYPTO_KEY: o cadastro continua, mas notas e
 * arquivos não abrem; com a chave certa, voltam a abrir).
 */
class PersistenciaTest {

    private static final String CHAVE = "glYWVqDfAkaYbLF5GDgW8R+L+8B0dMsBm1Jxw708xqQ=";
    /** Outra chave válida de 32 bytes (todos 0x01), para simular a CRYPTO_KEY trocada por engano. */
    private static final String OUTRA_CHAVE = "AQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQE=";
    private static final String SENHA_INICIAL = "senha123";
    private static final byte[] PDF = "%PDF-1.4 exame ficticio persistido".getBytes(StandardCharsets.US_ASCII);

    /** Sobe a aplicação completa sobre o banco em arquivo da pasta informada. */
    private static ConfigurableApplicationContext subir(Path pasta, String chave) {
        String url = "jdbc:h2:file:" + pasta.resolve("prontuario").toAbsolutePath().toString().replace('\\', '/');
        // Argumentos de linha de comando têm prioridade sobre application.yml e sobre o .env local.
        return new SpringApplicationBuilder(ProntuarioApplication.class).run(
                "--spring.datasource.url=" + url,
                "--spring.datasource.username=sa",
                "--spring.datasource.password=",
                "--app.crypto.key=" + chave,
                "--app.usuarios.senha-inicial=" + SENHA_INICIAL,
                "--spring.profiles.active=persistencia",   // nenhum perfil dev: sem os 20 pacientes fictícios
                "--server.port=0",
                "--spring.main.banner-mode=off");
    }

    /** Dados gravados na primeira execução e conferidos depois de reiniciar. */
    private record Gravado(long pacienteId, long exameId, long agendamentoId) { }

    private static Gravado gravarTudo(ConfigurableApplicationContext app) {
        PacienteResponse p = app.getBean(PacienteService.class).criar(
                new PacienteRequest("Maria Persistente", LocalDate.of(1985, 3, 2), "maria.p"));
        app.getBean(UsuarioService.class).criarAcessoPaciente(new UsuarioRequest("maria.p", "Senha@456", p.id()));

        RegistroResponse exame = app.getBean(RegistroService.class).criar(p.id(),
                new RegistroRequest(TipoRegistro.EXAME, "Glicemia", "90", "mg/dL", "Nota secreta persistida"),
                "arthur", "glicemia.pdf", PDF);

        SinalResponse sinal = app.getBean(SinalService.class).registrar(p.id(),
                new SinalRequest(null, 85, null, null), "arthur");
        assertFalse(sinal.alertas().isEmpty(), "SpO2 85% deveria gerar alerta já na primeira execução");

        LocalDateTime daqui3Dias = LocalDateTime.now().plusDays(3).withHour(10).withMinute(0).withSecond(0).withNano(0);
        AgendamentoResponse ag = app.getBean(AgendamentoService.class).criar(
                new AgendamentoRequest(p.id(), TipoAgendamento.CONSULTA, "Clínica geral", daqui3Dias), "bruna");

        app.getBean(UsuarioService.class).alterarSenha("bruna", SENHA_INICIAL, "NovaSenha@789");
        return new Gravado(p.id(), exame.id(), ag.id());
    }

    @Test
    void normalTudoQueFoiGravadoVoltaDepoisDeReiniciar(@TempDir Path pasta) {
        Gravado g;
        try (ConfigurableApplicationContext app = subir(pasta, CHAVE)) {
            g = gravarTudo(app);
        } // aqui a aplicação é desligada

        try (ConfigurableApplicationContext app = subir(pasta, CHAVE)) {
            // paciente e vínculo com o login
            List<PacienteResponse> lista = app.getBean(PacienteService.class).listar();
            assertTrue(lista.stream().anyMatch(p -> p.id() == g.pacienteId() && p.nome().equals("Maria Persistente")));
            assertEquals(Long.valueOf(g.pacienteId()), app.getBean(PacienteService.class).idPorUsuario("maria.p"));

            // prontuário: médico lê a nota decifrada e o arquivo do exame byte a byte
            RegistroService registros = app.getBean(RegistroService.class);
            List<RegistroResponse> historico = registros.historico(g.pacienteId(), true, "arthur");
            assertEquals(1, historico.size());
            assertEquals("Nota secreta persistida", historico.get(0).nota());
            assertEquals("glicemia.pdf", historico.get(0).anexoNome());
            assertArrayEquals(PDF, registros.baixarAnexo(g.pacienteId(), g.exameId(), true, "arthur").conteudo());

            // paciente continua vendo o próprio histórico, sem a nota
            List<RegistroResponse> visaoPaciente = registros.historico(g.pacienteId(), false, "maria.p");
            assertEquals(1, visaoPaciente.size());
            assertNull(visaoPaciente.get(0).nota());

            // alerta gerado antes de reiniciar continua no painel
            List<AlertaResponse> alertas = app.getBean(AlertaService.class).listar(g.pacienteId());
            assertFalse(alertas.isEmpty());
            assertEquals(Severidade.ALTA, alertas.get(0).severidade());

            // agendamento futuro continua na agenda
            assertTrue(app.getBean(AgendamentoService.class).listarFuturos(g.pacienteId()).stream()
                    .anyMatch(a -> a.id() == g.agendamentoId()));

            // senha trocada continua valendo; a carga inicial não voltou para senha123
            PasswordEncoder encoder = app.getBean(PasswordEncoder.class);
            String hash = app.getBean(UsuarioRepository.class).findByLogin("bruna").orElseThrow().getSenhaHash();
            assertTrue(encoder.matches("NovaSenha@789", hash));
            assertFalse(encoder.matches(SENHA_INICIAL, hash));
        }
    }

    @Test
    void limiteReiniciarVariasVezesNaoDuplicaCargaInicialNemDados(@TempDir Path pasta) {
        try (ConfigurableApplicationContext app = subir(pasta, CHAVE)) {
            assertEquals(6, app.getBean(UsuarioRepository.class).count(),
                    "carga inicial: admin, bruna, arthur, dra.helena, dr.carlos e felipe");
            assertEquals(0, app.getBean(PacienteRepository.class).count(), "sem perfil dev não há pacientes fictícios");
            gravarTudo(app);
            assertEquals(7, app.getBean(UsuarioRepository.class).count());
            assertEquals(1, app.getBean(PacienteRepository.class).count());
        }
        for (int vez = 1; vez <= 2; vez++) {
            try (ConfigurableApplicationContext app = subir(pasta, CHAVE)) {
                assertEquals(7, app.getBean(UsuarioRepository.class).count(), "reinício " + vez + " duplicou contas");
                assertEquals(1, app.getBean(PacienteRepository.class).count(), "reinício " + vez + " duplicou pacientes");
            }
        }
    }

    @Test
    void falhaOutraChaveNaoAbreNotasEArquivosEAChaveCertaRecupera(@TempDir Path pasta) {
        Gravado g;
        try (ConfigurableApplicationContext app = subir(pasta, CHAVE)) {
            g = gravarTudo(app);
        }

        try (ConfigurableApplicationContext app = subir(pasta, OUTRA_CHAVE)) {
            // o cadastro não é cifrado: continua lá
            assertTrue(app.getBean(PacienteService.class).listar().stream().anyMatch(p -> p.id() == g.pacienteId()));
            // nota e arquivo foram cifrados com a chave antiga: AES/GCM recusa e a API avisa
            RegistroService registros = app.getBean(RegistroService.class);
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> registros.historico(g.pacienteId(), true, "arthur"));
            assertTrue(e.getMessage().contains("chave incorreta"));
            assertThrows(IllegalStateException.class,
                    () -> registros.baixarAnexo(g.pacienteId(), g.exameId(), true, "arthur"));
        }

        // recuperação: com a chave original, tudo volta a abrir (nada foi perdido nem regravado)
        try (ConfigurableApplicationContext app = subir(pasta, CHAVE)) {
            RegistroService registros = app.getBean(RegistroService.class);
            assertEquals("Nota secreta persistida", registros.historico(g.pacienteId(), true, "arthur").get(0).nota());
            assertArrayEquals(PDF, registros.baixarAnexo(g.pacienteId(), g.exameId(), true, "arthur").conteudo());
        }
    }
}
