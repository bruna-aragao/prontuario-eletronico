package com.health.prontuario.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.health.prontuario.files.ArquivoAnexo;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.UUID;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Cliente HTTP da API (autenticação Basic). Não usa Swing: pode ser testado sem tela.
 * Toda chamada é bloqueante, então a interface deve chamá-la fora da thread de eventos
 * (veja ui.Tarefas).
 */
public class ApiClient {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    private final ObjectMapper json = new ObjectMapper();
    private final String baseUrl;
    private final String usuario;
    private volatile String autorizacao;

    public ApiClient(String baseUrl, String usuario, String senha) {
        this.baseUrl = baseUrl.trim().endsWith("/")
                ? baseUrl.trim().substring(0, baseUrl.trim().length() - 1) : baseUrl.trim();
        this.usuario = usuario;
        this.autorizacao = basic(usuario, senha);
    }

    private static String basic(String usuario, String senha) {
        return "Basic " + Base64.getEncoder().encodeToString((usuario + ":" + senha).getBytes(StandardCharsets.UTF_8));
    }

    public String getBaseUrl() { return baseUrl; }

    // ------------------------------------------------------------ operações

    public UsuarioLogado me() throws ApiException {
        JsonNode n = enviar("GET", "/me", null);
        Long pacienteId = n.hasNonNull("pacienteId") ? n.get("pacienteId").asLong() : null;
        return new UsuarioLogado(texto(n, "login"), texto(n, "perfil"), pacienteId);
    }

    public List<PacienteDto> listarPacientes() throws ApiException {
        List<PacienteDto> lista = new ArrayList<>();
        for (JsonNode n : enviar("GET", "/pacientes", null)) {
            lista.add(paciente(n));
        }
        return lista;
    }

    public PacienteDto criarPaciente(String nome, LocalDate nascimento, String usuario) throws ApiException {
        ObjectNode corpo = json.createObjectNode();
        corpo.put("nome", nome);
        corpo.put("dataNascimento", nascimento.toString());
        if (usuario != null && !usuario.isBlank()) {
            corpo.put("usuario", usuario.trim());
        }
        return paciente(enviar("POST", "/pacientes", corpo));
    }

    /** Recepção: cria a conta (perfil PACIENTE) de um paciente já cadastrado. */
    public void criarAcessoPaciente(String login, String senha, long pacienteId) throws ApiException {
        ObjectNode corpo = json.createObjectNode();
        corpo.put("login", login.trim());
        corpo.put("senha", senha);
        corpo.put("pacienteId", pacienteId);
        enviar("POST", "/usuarios", corpo);
    }

    /** Troca a senha de quem está logado e passa a usar a nova nas próximas chamadas. */
    public void alterarSenha(String senhaAtual, String novaSenha) throws ApiException {
        ObjectNode corpo = json.createObjectNode();
        corpo.put("senhaAtual", senhaAtual);
        corpo.put("novaSenha", novaSenha);
        enviar("PUT", "/me/senha", corpo);
        this.autorizacao = basic(usuario, novaSenha);
    }

    /** Qualquer sinal pode ser null (não medido), mas ao menos um deve vir preenchido. */
    public ResultadoSinal registrarSinal(long pacienteId, Integer frequencia, Integer saturacao,
                                         Double temperatura) throws ApiException {
        return registrarSinal(pacienteId, frequencia, saturacao, temperatura, null);
    }

    /** Igual ao anterior, informando quando a leitura foi medida (null = agora). */
    public ResultadoSinal registrarSinal(long pacienteId, Integer frequencia, Integer saturacao,
                                         Double temperatura, Instant medidoEm) throws ApiException {
        ObjectNode corpo = json.createObjectNode();
        if (medidoEm != null) corpo.put("medidoEm", medidoEm.toString());
        if (frequencia != null) corpo.put("frequenciaCardiaca", frequencia);
        if (saturacao != null) corpo.put("saturacaoO2", saturacao);
        if (temperatura != null) corpo.put("temperaturaC", temperatura);
        JsonNode n = enviar("POST", "/pacientes/" + pacienteId + "/sinais", corpo);
        List<AlertaDto> alertas = new ArrayList<>();
        for (JsonNode a : n.path("alertas")) {
            alertas.add(alerta(a));
        }
        return new ResultadoSinal(n.path("id").asLong(), alertas);
    }

    /** @param pacienteId filtra por paciente; null devolve os alertas de todos. */
    public List<AlertaDto> listarAlertas(Long pacienteId) throws ApiException {
        String caminho = pacienteId == null ? "/alertas" : "/alertas?pacienteId=" + pacienteId;
        List<AlertaDto> lista = new ArrayList<>();
        for (JsonNode n : enviar("GET", caminho, null)) {
            lista.add(alerta(n));
        }
        return lista;
    }

    public List<RegistroDto> historico(long pacienteId) throws ApiException {
        List<RegistroDto> lista = new ArrayList<>();
        for (JsonNode n : enviar("GET", "/pacientes/" + pacienteId + "/historico", null)) {
            lista.add(registro(n));
        }
        return lista;
    }

    /** tipo: EXAME, RECEITA ou ATENDIMENTO. unidade só se aplica a EXAME. nota é opcional. */
    public RegistroDto criarRegistro(long pacienteId, String tipo, String titulo, String detalhe,
                                     String unidade, String nota) throws ApiException {
        ObjectNode corpo = json.createObjectNode();
        corpo.put("tipo", tipo);
        corpo.put("titulo", titulo);
        corpo.put("detalhe", detalhe);
        if (unidade != null && !unidade.isBlank()) corpo.put("unidade", unidade.trim());
        if (nota != null && !nota.isBlank()) corpo.put("nota", nota);
        return registro(enviar("POST", "/pacientes/" + pacienteId + "/registros", corpo));
    }

    /** Exame: envia o registro e o arquivo (obrigatório) numa requisição multipart. */
    public RegistroDto criarExame(long pacienteId, String titulo, String resultado, String unidade,
                                  String nota, File anexo) throws ApiException {
        ObjectNode corpo = json.createObjectNode();
        corpo.put("tipo", "EXAME");
        corpo.put("titulo", titulo);
        corpo.put("detalhe", resultado);
        if (unidade != null && !unidade.isBlank()) corpo.put("unidade", unidade.trim());
        if (nota != null && !nota.isBlank()) corpo.put("nota", nota);
        byte[] bytes;
        try {
            bytes = Files.readAllBytes(anexo.toPath());
        } catch (IOException e) {
            throw new ApiException(0, "Não foi possível ler o arquivo \"" + anexo.getName() + "\".");
        }
        String limite = "----prontuario" + UUID.randomUUID();
        String tipoArquivo = ArquivoAnexo.tipoConteudo(anexo.getName());
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        try {
            out.write(("--" + limite + "\r\nContent-Disposition: form-data; name=\"registro\"\r\n"
                    + "Content-Type: application/json\r\n\r\n" + corpo + "\r\n").getBytes(StandardCharsets.UTF_8));
            out.write(("--" + limite + "\r\nContent-Disposition: form-data; name=\"anexo\"; filename=\""
                    + ArquivoAnexo.nomeSeguro(anexo.getName()) + "\"\r\nContent-Type: "
                    + (tipoArquivo == null ? "application/octet-stream" : tipoArquivo) + "\r\n\r\n")
                    .getBytes(StandardCharsets.UTF_8));
            out.write(bytes);
            out.write(("\r\n--" + limite + "--\r\n").getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new ApiException(0, "Não foi possível montar o envio do arquivo.");
        }
        HttpRequest req = montar("POST", "/pacientes/" + pacienteId + "/registros",
                "multipart/form-data; boundary=" + limite, HttpRequest.BodyPublishers.ofByteArray(out.toByteArray()),
                Duration.ofSeconds(60));
        HttpResponse<String> r = executar(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (r.statusCode() >= 200 && r.statusCode() < 300) {
            return registro(lerJson(r.body()));
        }
        throw erro(r.statusCode(), r.body());
    }

    /** Baixa o arquivo anexado a um exame (já decifrado pela API). */
    public ArquivoBaixado baixarAnexo(long pacienteId, long registroId) throws ApiException {
        HttpRequest req = montar("GET", "/pacientes/" + pacienteId + "/registros/" + registroId + "/anexo",
                null, HttpRequest.BodyPublishers.noBody(), Duration.ofSeconds(60));
        HttpResponse<byte[]> r = executar(req, HttpResponse.BodyHandlers.ofByteArray());
        if (r.statusCode() >= 200 && r.statusCode() < 300) {
            String cd = r.headers().firstValue("Content-Disposition").orElse("");
            String nome = "exame";
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("filename\\*?=(?:UTF-8'')?\"?([^\";]+)\"?").matcher(cd);
            if (m.find()) {
                nome = java.net.URLDecoder.decode(m.group(1).replace("+", "%2B"), StandardCharsets.UTF_8);
            }
            return new ArquivoBaixado(nome, r.body());
        }
        throw erro(r.statusCode(), new String(r.body(), StandardCharsets.UTF_8));
    }

    public AgendamentoDto criarAgendamento(long pacienteId, String tipo, String descricao,
                                           LocalDateTime dataHora) throws ApiException {
        ObjectNode corpo = json.createObjectNode();
        corpo.put("pacienteId", pacienteId);
        corpo.put("tipo", tipo);
        corpo.put("descricao", descricao.trim());
        corpo.put("dataHora", dataHora.withNano(0).toString());
        return agendamento(enviar("POST", "/agendamentos", corpo));
    }

    /** Agendamentos futuros; pacienteId null devolve os de todos os pacientes. */
    public List<AgendamentoDto> listarAgendamentos(Long pacienteId) throws ApiException {
        String caminho = pacienteId == null ? "/agendamentos" : "/agendamentos?pacienteId=" + pacienteId;
        List<AgendamentoDto> lista = new ArrayList<>();
        for (JsonNode n : enviar("GET", caminho, null)) {
            lista.add(agendamento(n));
        }
        return lista;
    }

    public void cancelarAgendamento(long id) throws ApiException {
        enviar("PATCH", "/agendamentos/" + id + "/cancelar", null);
    }

    // ------------------------------------------------------------ HTTP

    private HttpRequest montar(String metodo, String caminho, String contentType,
                               HttpRequest.BodyPublisher corpo, Duration timeout) throws ApiException {
        HttpRequest.Builder b;
        try {
            b = HttpRequest.newBuilder(URI.create(baseUrl + caminho));
        } catch (IllegalArgumentException e) {
            throw new ApiException(0, "Endereço da API inválido: " + baseUrl);
        }
        b.timeout(timeout).header("Authorization", autorizacao).header("Accept", "*/*");
        if (contentType != null) {
            b.header("Content-Type", contentType);
        }
        return b.method(metodo, corpo).build();
    }

    private <T> HttpResponse<T> executar(HttpRequest req, HttpResponse.BodyHandler<T> tratador) throws ApiException {
        try {
            return http.send(req, tratador);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(0, "Operação interrompida.");
        } catch (HttpTimeoutException e) {
            throw new ApiException(0, "A API demorou demais para responder. Tente novamente.");
        } catch (IOException e) {
            throw new ApiException(0, "Não foi possível conectar à API em " + baseUrl
                    + ". Verifique se ela está em execução.");
        }
    }


    private JsonNode enviar(String metodo, String caminho, JsonNode corpo) throws ApiException {
        HttpRequest.Builder b;
        try {
            b = HttpRequest.newBuilder(URI.create(baseUrl + caminho));
        } catch (IllegalArgumentException e) {
            throw new ApiException(0, "Endereço da API inválido: " + baseUrl);
        }
        b.timeout(TIMEOUT).header("Authorization", autorizacao).header("Accept", "application/json");
        if (corpo == null) {
            b.method(metodo, HttpRequest.BodyPublishers.noBody());
        } else {
            b.header("Content-Type", "application/json")
             .method(metodo, HttpRequest.BodyPublishers.ofString(corpo.toString(), StandardCharsets.UTF_8));
        }

        HttpResponse<String> resposta;
        try {
            resposta = http.send(b.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(0, "Operação interrompida.");
        } catch (HttpTimeoutException e) {
            throw new ApiException(0, "A API demorou demais para responder. Tente novamente.");
        } catch (IOException e) {
            throw new ApiException(0, "Não foi possível conectar à API em " + baseUrl
                    + ". Verifique se ela está em execução.");
        }

        int status = resposta.statusCode();
        if (status >= 200 && status < 300) {
            return lerJson(resposta.body());
        }
        throw erro(status, resposta.body());
    }

    private ApiException erro(int status, String corpo) {
        JsonNode n = lerJsonOuVazio(corpo);
        String mensagemApi = n.hasNonNull("mensagem") ? n.get("mensagem").asText() : null;
        switch (status) {
            case 401:
                return new ApiException(status, "Usuário ou senha incorretos.");
            case 403:
                return new ApiException(status, "Você não tem permissão para realizar esta operação.");
            case 400:
                StringBuilder sb = new StringBuilder(mensagemApi != null ? mensagemApi : "Dados inválidos.");
                for (JsonNode d : n.path("detalhes")) {
                    sb.append("\n• ").append(d.asText());
                }
                return new ApiException(status, sb.toString());
            case 404:
                return new ApiException(status, mensagemApi != null ? mensagemApi : "Registro não encontrado.");
            default:
                return new ApiException(status, "A API respondeu com erro (" + status + "). Tente novamente.");
        }
    }

    private JsonNode lerJson(String corpo) throws ApiException {
        try {
            return corpo == null || corpo.isBlank() ? json.createObjectNode() : json.readTree(corpo);
        } catch (IOException e) {
            throw new ApiException(0, "Resposta da API em formato inesperado.");
        }
    }

    private JsonNode lerJsonOuVazio(String corpo) {
        try {
            return corpo == null || corpo.isBlank() ? json.createObjectNode() : json.readTree(corpo);
        } catch (IOException e) {
            return json.createObjectNode();
        }
    }

    // ------------------------------------------------------------ conversão

    private static String texto(JsonNode n, String campo) {
        return n.hasNonNull(campo) ? n.get(campo).asText() : null;
    }

    private static PacienteDto paciente(JsonNode n) {
        String nasc = texto(n, "dataNascimento");
        return new PacienteDto(n.path("id").asLong(), texto(n, "nome"),
                nasc == null ? null : LocalDate.parse(nasc));
    }

    private static AlertaDto alerta(JsonNode n) {
        return new AlertaDto(n.path("id").asLong(), n.path("pacienteId").asLong(),
                texto(n, "pacienteNome"), texto(n, "regra"), texto(n, "severidade"),
                texto(n, "justificativa"), instante(texto(n, "criadoEm")));
    }

    private static RegistroDto registro(JsonNode n) {
        return new RegistroDto(n.path("id").asLong(), texto(n, "tipo"), texto(n, "titulo"),
                texto(n, "detalhe"), texto(n, "unidade"), texto(n, "responsavel"),
                instante(texto(n, "criadoEm")), texto(n, "nota"),
                texto(n, "anexoNome"), n.hasNonNull("anexoTamanho") ? n.get("anexoTamanho").asLong() : null);
    }

    private static AgendamentoDto agendamento(JsonNode n) {
        String quando = texto(n, "dataHora");
        return new AgendamentoDto(n.path("id").asLong(), n.path("pacienteId").asLong(),
                texto(n, "pacienteNome"), texto(n, "tipo"), texto(n, "descricao"),
                quando == null ? null : LocalDateTime.parse(quando));
    }

    private static Instant instante(String texto) {
        return texto == null ? null : Instant.parse(texto);
    }
}
