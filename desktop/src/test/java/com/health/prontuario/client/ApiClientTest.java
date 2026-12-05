package com.health.prontuario.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Testa o cliente contra uma API falsa (servidor HTTP do próprio JDK), sem Spring nem banco. */
class ApiClientTest {

    private HttpServer servidor;
    private final AtomicReference<String> ultimoCorpo = new AtomicReference<>();
    private final AtomicReference<String> ultimaAutorizacao = new AtomicReference<>();
    private final AtomicReference<String> ultimaRota = new AtomicReference<>();

    private ApiClient cliente() {
        return new ApiClient("http://localhost:" + servidor.getAddress().getPort() + "/", "medico", "Senha@Test123");
    }

    private void responder(String caminho, int status, String corpo) {
        servidor.createContext(caminho, ex -> {
            ultimaRota.set(ex.getRequestMethod() + " " + ex.getRequestURI());
            ultimaAutorizacao.set(ex.getRequestHeaders().getFirst("Authorization"));
            ultimoCorpo.set(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            enviar(ex, status, corpo);
        });
    }

    private static void enviar(HttpExchange ex, int status, String corpo) throws IOException {
        byte[] bytes = corpo.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        ex.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
        if (bytes.length > 0) {
            ex.getResponseBody().write(bytes);
        }
        ex.close();
    }

    @BeforeEach
    void subir() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        servidor.start();
    }

    @AfterEach
    void parar() {
        servidor.stop(0);
    }

    @Test
    void enviaCredenciaisBasicELeOPerfil() throws Exception {
        responder("/me", 200, "{\"login\":\"paciente\",\"perfil\":\"PACIENTE\",\"pacienteId\":7}");
        UsuarioLogado u = cliente().me();
        assertEquals("paciente", u.login());
        assertEquals(Perfil.PACIENTE, u.perfil());
        assertEquals(7L, u.pacienteId());
        String esperado = "Basic " + Base64.getEncoder()
                .encodeToString("medico:Senha@Test123".getBytes(StandardCharsets.UTF_8));
        assertEquals(esperado, ultimaAutorizacao.get());
    }

    @Test
    void pacienteIdNuloEhTratadoComoAusente() throws Exception {
        responder("/me", 200, "{\"login\":\"medico\",\"perfil\":\"MEDICO\",\"pacienteId\":null}");
        assertNull(cliente().me().pacienteId());
    }

    @Test
    void listaPacientes() throws Exception {
        responder("/pacientes", 200,
                "[{\"id\":1,\"nome\":\"Ana\",\"dataNascimento\":\"1990-03-25\"},"
                        + "{\"id\":2,\"nome\":\"Bia\",\"dataNascimento\":\"1985-01-02\"}]");
        List<PacienteDto> lista = cliente().listarPacientes();
        assertEquals(2, lista.size());
        assertEquals("Ana", lista.get(0).nome());
        assertEquals(LocalDate.of(1985, 1, 2), lista.get(1).dataNascimento());
        assertEquals("Ana (nº 1)", lista.get(0).toString());
    }

    @Test
    void criarPacienteEnviaJsonSemUsuarioQuandoVazio() throws Exception {
        responder("/pacientes", 201, "{\"id\":9,\"nome\":\"Caio\",\"dataNascimento\":\"2000-05-10\"}");
        PacienteDto p = cliente().criarPaciente("Caio", LocalDate.of(2000, 5, 10), "  ");
        assertEquals(9, p.id());
        assertEquals("POST /pacientes", ultimaRota.get());
        assertTrue(ultimoCorpo.get().contains("\"dataNascimento\":\"2000-05-10\""));
        assertTrue(!ultimoCorpo.get().contains("usuario"));
    }

    @Test
    void registrarSinalEnviaSoOsCamposPreenchidosELeOsAlertas() throws Exception {
        responder("/pacientes/3/sinais", 201,
                "{\"id\":50,\"pacienteId\":3,\"medidoEm\":\"2026-12-04T00:15:04Z\",\"alertas\":["
                        + "{\"id\":5,\"pacienteId\":3,\"pacienteNome\":\"Ana\",\"regra\":\"LIMITES_VITAIS\","
                        + "\"severidade\":\"ALTA\",\"justificativa\":\"Saturação 85% abaixo de 90%\","
                        + "\"criadoEm\":\"2026-12-04T00:15:04.911498Z\"}]}");
        ResultadoSinal r = cliente().registrarSinal(3, null, 85, null);
        assertEquals(1, r.alertas().size());
        assertEquals("ALTA", r.alertas().get(0).severidade());
        assertEquals(2026, r.alertas().get(0).criadoEm().atZone(java.time.ZoneOffset.UTC).getYear());
        assertTrue(ultimoCorpo.get().contains("\"saturacaoO2\":85"));
        assertTrue(!ultimoCorpo.get().contains("frequenciaCardiaca"));
        assertTrue(!ultimoCorpo.get().contains("temperaturaC"));
    }

    @Test
    void listarAlertasUsaFiltroSomenteQuandoInformado() throws Exception {
        responder("/alertas", 200, "[]");
        cliente().listarAlertas(null);
        assertEquals("GET /alertas", ultimaRota.get());
        cliente().listarAlertas(4L);
        assertEquals("GET /alertas?pacienteId=4", ultimaRota.get());
    }

    @Test
    void historicoNaoTrazNotaParaPaciente() throws Exception {
        responder("/pacientes/1/historico", 200,
                "[{\"id\":1,\"tipo\":\"EXAME\",\"titulo\":\"Glicemia\",\"detalhe\":\"90\","
                        + "\"unidade\":\"mg/dL\",\"responsavel\":\"medico\",\"criadoEm\":\"2026-12-04T00:00:00Z\"}]");
        List<RegistroDto> h = cliente().historico(1);
        assertEquals("Glicemia", h.get(0).titulo());
        assertNull(h.get(0).nota());
    }

    @Test
    void criarRegistroEnviaNotaEUnidade() throws Exception {
        responder("/pacientes/1/registros", 201,
                "{\"id\":2,\"tipo\":\"EXAME\",\"titulo\":\"Hemoglobina\",\"detalhe\":\"13.5\",\"unidade\":\"g/dL\","
                        + "\"responsavel\":\"medico\",\"criadoEm\":\"2026-12-04T00:00:00Z\",\"nota\":\"ok\"}");
        RegistroDto r = cliente().criarRegistro(1, "EXAME", "Hemoglobina", "13.5", "g/dL", "ok");
        assertEquals("ok", r.nota());
        assertTrue(ultimoCorpo.get().contains("\"tipo\":\"EXAME\""));
        assertTrue(ultimoCorpo.get().contains("\"nota\":\"ok\""));
    }

    @Test
    void erro401VirouMensagemDeLogin() {
        responder("/me", 401, "");
        ApiException e = assertThrows(ApiException.class, () -> cliente().me());
        assertEquals(401, e.getStatus());
        assertEquals("Usuário ou senha incorretos.", e.getMessage());
    }

    @Test
    void erro403VirouMensagemDePermissao() {
        responder("/pacientes", 403, "");
        ApiException e = assertThrows(ApiException.class,
                () -> cliente().criarPaciente("X", LocalDate.of(2000, 1, 1), null));
        assertEquals(403, e.getStatus());
        assertTrue(e.getMessage().contains("permissão"));
    }

    @Test
    void erro400MostraMensagemEDetalhesDaApi() {
        responder("/pacientes/1/sinais", 400,
                "{\"status\":400,\"mensagem\":\"Dados inválidos. Corrija os campos indicados.\","
                        + "\"detalhes\":[\"saturacaoO2: deve ser menor ou igual a 100\"]}");
        ApiException e = assertThrows(ApiException.class, () -> cliente().registrarSinal(1, null, 150, null));
        assertTrue(e.getMessage().startsWith("Dados inválidos."));
        assertTrue(e.getMessage().contains("saturacaoO2"));
    }

    @Test
    void erro404UsaMensagemDaApi() {
        responder("/pacientes/999/sinais", 404, "{\"status\":404,\"mensagem\":\"Paciente 999 não encontrado\",\"detalhes\":[]}");
        ApiException e = assertThrows(ApiException.class, () -> cliente().registrarSinal(999, 80, null, null));
        assertEquals("Paciente 999 não encontrado", e.getMessage());
    }

    @Test
    void erro500NaoVazaDetalhesInternos() {
        responder("/alertas", 500, "{\"trace\":\"NullPointerException em Foo.java\"}");
        ApiException e = assertThrows(ApiException.class, () -> cliente().listarAlertas(null));
        assertTrue(!e.getMessage().contains("NullPointer"));
        assertTrue(e.getMessage().contains("500"));
    }

    @Test
    void apiForaDoArEhExplicadaEmPortugues() {
        int porta = servidor.getAddress().getPort();
        servidor.stop(0);
        ApiClient c = new ApiClient("http://localhost:" + porta, "medico", "Senha@Test123");
        ApiException e = assertThrows(ApiException.class, c::me);
        assertEquals(0, e.getStatus());
        assertTrue(e.getMessage().contains("Não foi possível conectar"));
    }

    @Test
    void respostaQueNaoEJsonEhTratada() {
        responder("/me", 200, "isto não é json");
        ApiException e = assertThrows(ApiException.class, () -> cliente().me());
        assertTrue(e.getMessage().contains("formato inesperado"));
    }

    @Test
    void enderecoInvalidoGeraMensagem() {
        ApiClient c = new ApiClient("http://host com espaco", "a", "b");
        ApiException e = assertThrows(ApiException.class, c::me);
        assertTrue(e.getMessage().contains("Endereço da API inválido"));
    }

    @Test
    void criarAcessoPacienteEnviaLoginSenhaEPaciente() throws Exception {
        responder("/usuarios", 201, "{\"id\":5,\"login\":\"marta\",\"perfil\":\"PACIENTE\",\"pacienteId\":7}");
        cliente().criarAcessoPaciente(" marta ", "minhasenha", 7);
        assertEquals("POST /usuarios", ultimaRota.get());
        assertTrue(ultimoCorpo.get().contains("\"login\":\"marta\""));
        assertTrue(ultimoCorpo.get().contains("\"pacienteId\":7"));
    }

    @Test
    void alterarSenhaPassaAUsarANovaSenhaNasProximasChamadas() throws Exception {
        responder("/me/senha", 204, "");
        responder("/me", 200, "{\"login\":\"medico\",\"perfil\":\"MEDICO\",\"pacienteId\":null}");
        ApiClient c = cliente();
        c.alterarSenha("Senha@Test123", "NovaSenha@456");
        assertEquals("PUT /me/senha", ultimaRota.get());
        assertTrue(ultimoCorpo.get().contains("\"novaSenha\":\"NovaSenha@456\""));
        c.me();
        String esperado = "Basic " + Base64.getEncoder().encodeToString("medico:NovaSenha@456".getBytes(StandardCharsets.UTF_8));
        assertEquals(esperado, ultimaAutorizacao.get());
    }

    @Test
    void alterarSenhaComSenhaAtualErradaMantemACredencialAntiga() throws Exception {
        responder("/me/senha", 400, "{\"status\":400,\"mensagem\":\"A senha atual está incorreta.\",\"detalhes\":[]}");
        responder("/me", 200, "{\"login\":\"medico\",\"perfil\":\"MEDICO\",\"pacienteId\":null}");
        ApiClient c = cliente();
        ApiException e = assertThrows(ApiException.class, () -> c.alterarSenha("errada", "NovaSenha@456"));
        assertEquals("A senha atual está incorreta.", e.getMessage());
        c.me();
        String antiga = "Basic " + Base64.getEncoder().encodeToString("medico:Senha@Test123".getBytes(StandardCharsets.UTF_8));
        assertEquals(antiga, ultimaAutorizacao.get());
    }

    @Test
    void criarExameEnviaMultipartComRegistroEArquivo() throws Exception {
        java.io.File arq = java.io.File.createTempFile("hemograma", ".pdf");
        arq.deleteOnExit();
        java.nio.file.Files.write(arq.toPath(), "%PDF-1.4 conteudo".getBytes(StandardCharsets.US_ASCII));
        responder("/pacientes/7/registros", 201,
                "{\"id\":3,\"tipo\":\"EXAME\",\"titulo\":\"Hemograma\",\"detalhe\":\"normal\",\"unidade\":\"g/dL\","
                + "\"responsavel\":\"arthur\",\"criadoEm\":\"2026-12-03T10:00:00Z\",\"anexoNome\":\"x.pdf\",\"anexoTamanho\":17}");
        RegistroDto r = cliente().criarExame(7, "Hemograma", "normal", "g/dL", "nota", arq);
        assertEquals("x.pdf", r.anexoNome());
        assertEquals(17L, r.anexoTamanho());
        assertEquals("POST /pacientes/7/registros", ultimaRota.get());
        String corpo = ultimoCorpo.get();
        assertTrue(corpo.contains("name=\"registro\"") && corpo.contains("\"tipo\":\"EXAME\""));
        assertTrue(corpo.contains("name=\"anexo\"; filename=\"hemograma") && corpo.contains("Content-Type: application/pdf"));
        assertTrue(corpo.contains("%PDF-1.4 conteudo"));
    }

    @Test
    void criarExameMostraAMensagemDaApiQuandoArquivoEhRecusado() throws Exception {
        java.io.File arq = java.io.File.createTempFile("falso", ".pdf");
        arq.deleteOnExit();
        java.nio.file.Files.write(arq.toPath(), "x".getBytes(StandardCharsets.US_ASCII));
        responder("/pacientes/7/registros", 400,
                "{\"status\":400,\"mensagem\":\"O conteúdo do arquivo não corresponde à extensão.\",\"detalhes\":[]}");
        ApiException e = assertThrows(ApiException.class, () -> cliente().criarExame(7, "H", "n", "u", null, arq));
        assertEquals(400, e.getStatus());
        assertTrue(e.getMessage().contains("não corresponde"));
    }

    @Test
    void baixarAnexoDevolveNomeEConteudo() throws Exception {
        servidor.createContext("/pacientes/7/registros/3/anexo", ex -> {
            ultimaRota.set(ex.getRequestMethod() + " " + ex.getRequestURI());
            byte[] pdf = "%PDF-1.4 conteudo".getBytes(StandardCharsets.US_ASCII);
            ex.getResponseHeaders().add("Content-Type", "application/pdf");
            ex.getResponseHeaders().add("Content-Disposition", "attachment; filename=\"hemograma.pdf\"");
            ex.sendResponseHeaders(200, pdf.length);
            ex.getResponseBody().write(pdf);
            ex.close();
        });
        ArquivoBaixado a = cliente().baixarAnexo(7, 3);
        assertEquals("hemograma.pdf", a.nome());
        assertEquals("%PDF-1.4 conteudo", new String(a.conteudo(), StandardCharsets.US_ASCII));
        assertEquals("GET /pacientes/7/registros/3/anexo", ultimaRota.get());
    }

    @Test
    void baixarAnexoSemPermissaoGeraMensagemClara() {
        responder("/pacientes/7/registros/3/anexo", 403, "");
        ApiException e = assertThrows(ApiException.class, () -> cliente().baixarAnexo(7, 3));
        assertEquals(403, e.getStatus());
    }

    @Test
    void agendamentoCriaListaECancela() throws Exception {
        responder("/agendamentos", 201, "{\"id\":4,\"pacienteId\":7,\"pacienteNome\":\"Ana\",\"tipo\":\"CONSULTA\","
                + "\"descricao\":\"Cardiologia\",\"dataHora\":\"2026-12-10T14:30:00\",\"status\":\"AGENDADO\"}");
        AgendamentoDto a = cliente().criarAgendamento(7, "CONSULTA", " Cardiologia ", java.time.LocalDateTime.of(2026, 12, 10, 14, 30));
        assertEquals(java.time.LocalDateTime.of(2026, 12, 10, 14, 30), a.dataHora());
        assertEquals("Ana", a.pacienteNome());
        assertTrue(ultimoCorpo.get().contains("\"dataHora\":\"2026-12-10T14:30:00\"") || ultimoCorpo.get().contains("\"dataHora\":\"2026-12-10T14:30\""));
        assertTrue(ultimoCorpo.get().contains("\"descricao\":\"Cardiologia\""));
    }

    @Test
    void listarEcancelarAgendamentoUsamAsRotasCertas() throws Exception {
        responder("/agendamentos", 200, "[{\"id\":4,\"pacienteId\":7,\"pacienteNome\":\"Ana\",\"tipo\":\"EXAME\","
                + "\"descricao\":\"Hemograma\",\"dataHora\":\"2026-12-10T08:00:00\",\"status\":\"AGENDADO\"}]");
        List<AgendamentoDto> l = cliente().listarAgendamentos(7L);
        assertEquals(1, l.size());
        assertEquals("GET /agendamentos?pacienteId=7", ultimaRota.get());
        cliente().listarAgendamentos(null);
        assertEquals("GET /agendamentos", ultimaRota.get());
        responder("/agendamentos/4/cancelar", 200, "{\"id\":4}");
        cliente().cancelarAgendamento(4);
        assertEquals("PATCH /agendamentos/4/cancelar", ultimaRota.get());
    }
}
