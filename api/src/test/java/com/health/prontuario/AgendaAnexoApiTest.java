package com.health.prontuario;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

/** Agenda (recepção) e anexo obrigatório de exames: cenários normal, limite e falha. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AgendaAnexoApiTest {

    private static final String SENHA = "Senha@Test123";
    private static final byte[] PDF = "%PDF-1.4 conteudo do exame".getBytes(StandardCharsets.US_ASCII);

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper om;
    @Autowired com.health.prontuario.repository.AnexoExameRepository anexos;

    private long novoPaciente(String usuario) throws Exception {
        String corpo = "{\"nome\":\"Paciente Agenda\",\"dataNascimento\":\"1990-01-01\""
                + (usuario == null ? "" : ",\"usuario\":\"" + usuario + "\"") + "}";
        String json = mvc.perform(post("/pacientes").with(httpBasic("bruna", SENHA))
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return om.readTree(json).get("id").asLong();
    }

    private static String agenda(long pacienteId, String tipo, String descricao, LocalDateTime quando) {
        return "{\"pacienteId\":" + pacienteId + ",\"tipo\":\"" + tipo + "\",\"descricao\":\"" + descricao
                + "\",\"dataHora\":\"" + quando.withNano(0) + "\"}";
    }

    private MockMultipartHttpServletRequestBuilder exame(long id, String tipo, String unidade) {
        String json = "{\"tipo\":\"" + tipo + "\",\"titulo\":\"Hemograma\",\"detalhe\":\"normal\""
                + (unidade == null ? "" : ",\"unidade\":\"" + unidade + "\"") + "}";
        return multipart("/pacientes/" + id + "/registros")
                .file(new MockMultipartFile("registro", "", "application/json", json.getBytes(StandardCharsets.UTF_8)));
    }

    // ------------------------------------------------------------ agenda

    @Test
    void recepcaoAgendaConsultaEVeNaLista() throws Exception {
        long id = novoPaciente(null);
        LocalDateTime quando = LocalDateTime.now().plusDays(3);
        mvc.perform(post("/agendamentos").with(httpBasic("bruna", SENHA)).contentType(MediaType.APPLICATION_JSON)
                        .content(agenda(id, "CONSULTA", "Cardiologia", quando)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("AGENDADO"))
                .andExpect(jsonPath("$.tipo").value("CONSULTA"));
        mvc.perform(get("/agendamentos").param("pacienteId", String.valueOf(id)).with(httpBasic("bruna", SENHA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].descricao").value("Cardiologia"))
                .andExpect(jsonPath("$[0].pacienteId").value(id));
    }

    @Test
    void agendaRecusaDataPassadaHorarioRepetidoEPacienteInexistente() throws Exception {
        long id = novoPaciente(null);
        mvc.perform(post("/agendamentos").with(httpBasic("bruna", SENHA)).contentType(MediaType.APPLICATION_JSON)
                        .content(agenda(id, "EXAME", "Hemograma", LocalDateTime.now().minusMinutes(5))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value(containsString("futuras")));
        LocalDateTime quando = LocalDateTime.now().plusDays(2);
        mvc.perform(post("/agendamentos").with(httpBasic("bruna", SENHA)).contentType(MediaType.APPLICATION_JSON)
                        .content(agenda(id, "EXAME", "Hemograma", quando))).andExpect(status().isCreated());
        mvc.perform(post("/agendamentos").with(httpBasic("bruna", SENHA)).contentType(MediaType.APPLICATION_JSON)
                        .content(agenda(id, "CONSULTA", "Clínica geral", quando)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value(containsString("mesmo horário")));
        mvc.perform(post("/agendamentos").with(httpBasic("bruna", SENHA)).contentType(MediaType.APPLICATION_JSON)
                        .content(agenda(999999, "EXAME", "Hemograma", quando.plusDays(1))))
                .andExpect(status().isNotFound());
        mvc.perform(post("/agendamentos").with(httpBasic("bruna", SENHA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pacienteId\":" + id + ",\"tipo\":\"EXAME\",\"descricao\":\"\",\"dataHora\":\"" + quando.plusDays(5).withNano(0) + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void cancelarSaiDaListaECancelarDeNovoFalha() throws Exception {
        long id = novoPaciente(null);
        String json = mvc.perform(post("/agendamentos").with(httpBasic("bruna", SENHA)).contentType(MediaType.APPLICATION_JSON)
                        .content(agenda(id, "CONSULTA", "Dermatologia", LocalDateTime.now().plusDays(4))))
                .andReturn().getResponse().getContentAsString();
        long ag = om.readTree(json).get("id").asLong();
        mvc.perform(patch("/agendamentos/" + ag + "/cancelar").with(httpBasic("bruna", SENHA)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELADO"));
        mvc.perform(get("/agendamentos").param("pacienteId", String.valueOf(id)).with(httpBasic("bruna", SENHA)))
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(patch("/agendamentos/" + ag + "/cancelar").with(httpBasic("bruna", SENHA)))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/agendamentos/999999/cancelar").with(httpBasic("bruna", SENHA)))
                .andExpect(status().isNotFound());
    }

    @Test
    void concluirAgendaSaiDaListaERecusaConcluirOuCancelarDepois() throws Exception {
        long id = novoPaciente(null);
        String json = mvc.perform(post("/agendamentos").with(httpBasic("bruna", SENHA)).contentType(MediaType.APPLICATION_JSON)
                        .content(agenda(id, "EXAME", "Ultrassom", LocalDateTime.now().plusDays(3))))
                .andReturn().getResponse().getContentAsString();
        long ag = om.readTree(json).get("id").asLong();
        mvc.perform(patch("/agendamentos/" + ag + "/concluir").with(httpBasic("arthur", SENHA)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONCLUIDO"));
        mvc.perform(get("/agendamentos").param("pacienteId", String.valueOf(id)).with(httpBasic("arthur", SENHA)))
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(patch("/agendamentos/" + ag + "/concluir").with(httpBasic("arthur", SENHA)))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/agendamentos/" + ag + "/cancelar").with(httpBasic("bruna", SENHA)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void recepcaoNaoVeProntuarioSinaisNemAlertas() throws Exception {
        long id = novoPaciente(null);
        mvc.perform(get("/pacientes/" + id + "/historico").with(httpBasic("bruna", SENHA))).andExpect(status().isForbidden());
        mvc.perform(get("/alertas").with(httpBasic("bruna", SENHA))).andExpect(status().isForbidden());
        mvc.perform(post("/pacientes/" + id + "/sinais").with(httpBasic("bruna", SENHA))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"saturacaoO2\":80}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/agendamentos").with(httpBasic("felipe", SENHA)).contentType(MediaType.APPLICATION_JSON)
                        .content(agenda(id, "EXAME", "Hemograma", LocalDateTime.now().plusDays(1))))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------ anexo do exame

    @Test
    void exameComArquivoGuardaCifradoEDevolveIgualParaOMedico() throws Exception {
        long meu = novoPaciente("felipe2");
        String json = mvc.perform(exame(meu, "EXAME", "g/dL")
                        .file(new MockMultipartFile("anexo", "hemograma.pdf", "application/pdf", PDF))
                        .with(httpBasic("arthur", SENHA)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.anexoNome").value("hemograma.pdf"))
                .andExpect(jsonPath("$.anexoTamanho").value(PDF.length))
                .andReturn().getResponse().getContentAsString();
        long reg = om.readTree(json).get("id").asLong();

        byte[] doMedico = mvc.perform(get("/pacientes/" + meu + "/registros/" + reg + "/anexo").with(httpBasic("arthur", SENHA)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andExpect(header().string("Content-Disposition", containsString("hemograma.pdf")))
                .andReturn().getResponse().getContentAsByteArray();
        assertArrayEquals(PDF, doMedico);

        // no banco o conteúdo não fica legível
        byte[] noBanco = anexos.findByExameId(reg).orElseThrow().getConteudoCifrado();
        org.junit.jupiter.api.Assertions.assertFalse(java.util.Arrays.equals(PDF, noBanco));
        org.junit.jupiter.api.Assertions.assertFalse(new String(noBanco, StandardCharsets.ISO_8859_1).contains("conteudo do exame"));

        // histórico mostra o nome do arquivo ao médico
        mvc.perform(get("/pacientes/" + meu + "/historico").with(httpBasic("arthur", SENHA)))
                .andExpect(content().string(containsString("hemograma.pdf")));
    }

    @Test
    void exameSemArquivoEhRecusadoPorJsonEPorMultipartSemAnexo() throws Exception {
        long id = novoPaciente(null);
        String corpo = "{\"tipo\":\"EXAME\",\"titulo\":\"Hemograma\",\"detalhe\":\"normal\",\"unidade\":\"g/dL\"}";
        mvc.perform(post("/pacientes/" + id + "/registros").with(httpBasic("arthur", SENHA))
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value(containsString("arquivo anexo")));
        mvc.perform(exame(id, "EXAME", "g/dL").with(httpBasic("arthur", SENHA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value(containsString("arquivo anexo")));
    }

    @Test
    void anexoInvalidoEhRecusado() throws Exception {
        long id = novoPaciente(null);
        mvc.perform(exame(id, "EXAME", "g/dL")
                        .file(new MockMultipartFile("anexo", "virus.exe", "application/octet-stream", PDF))
                        .with(httpBasic("arthur", SENHA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value(containsString("PDF, PNG ou JPG")));
        mvc.perform(exame(id, "EXAME", "g/dL")
                        .file(new MockMultipartFile("anexo", "falso.pdf", "application/pdf", "texto qualquer".getBytes(StandardCharsets.UTF_8)))
                        .with(httpBasic("arthur", SENHA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value(containsString("não corresponde")));
        mvc.perform(exame(id, "EXAME", "g/dL")
                        .file(new MockMultipartFile("anexo", "vazio.pdf", "application/pdf", new byte[0]))
                        .with(httpBasic("arthur", SENHA)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void receitaNaoAceitaAnexo() throws Exception {
        long id = novoPaciente(null);
        mvc.perform(exame(id, "RECEITA", null)
                        .file(new MockMultipartFile("anexo", "r.pdf", "application/pdf", PDF))
                        .with(httpBasic("arthur", SENHA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value(containsString("Só exames")));
    }

    @Test
    void pacienteNaoBaixaArquivoDeOutroPacienteNemRecepcaoBaixa() throws Exception {
        long dono = novoPaciente("dono.exame");
        long outro = novoPaciente(null);
        String json = mvc.perform(exame(outro, "EXAME", "g/dL")
                        .file(new MockMultipartFile("anexo", "outro.pdf", "application/pdf", PDF))
                        .with(httpBasic("arthur", SENHA)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long reg = om.readTree(json).get("id").asLong();
        // felipe (paciente) não é dono do prontuário "outro"
        mvc.perform(get("/pacientes/" + outro + "/registros/" + reg + "/anexo").with(httpBasic("felipe", SENHA)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/pacientes/" + outro + "/registros/" + reg + "/anexo").with(httpBasic("bruna", SENHA)))
                .andExpect(status().isForbidden());
        // registro que não pertence ao paciente informado
        mvc.perform(get("/pacientes/" + dono + "/registros/" + reg + "/anexo").with(httpBasic("arthur", SENHA)))
                .andExpect(status().isNotFound());
    }
}
