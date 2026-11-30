package com.health.prontuario;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.health.prontuario.model.RegistroClinico;
import com.health.prontuario.repository.RegistroClinicoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProntuarioApiTest {

    private static final String SENHA = "senha123";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper om;
    @Autowired RegistroClinicoRepository registros;

    private long criarPaciente(String usuario) throws Exception {
        ObjectNode body = om.createObjectNode().put("nome", "Ana Teste").put("dataNascimento", "1990-05-10");
        if (usuario != null) {
            body.put("usuario", usuario);
        }
        String json = mvc.perform(post("/pacientes").with(httpBasic("recepcao", SENHA))
                        .contentType(MediaType.APPLICATION_JSON).content(body.toString()))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return om.readTree(json).get("id").asLong();
    }

    private void registrarNota(long id, String nota) throws Exception {
        String body = "{\"tipo\":\"EXAME\",\"titulo\":\"Glicemia\",\"detalhe\":\"90\",\"unidade\":\"mg/dL\",\"nota\":\"" + nota + "\"}";
        mvc.perform(post("/pacientes/" + id + "/registros").with(httpBasic("medico", SENHA))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void semLoginRetorna401() throws Exception {
        mvc.perform(get("/alertas")).andExpect(status().isUnauthorized());
    }

    @Test
    void leitorNaoAlteraRegistros() throws Exception {
        long id = criarPaciente(null);
        String body = "{\"tipo\":\"RECEITA\",\"titulo\":\"X\",\"detalhe\":\"Y\"}";
        mvc.perform(post("/pacientes/" + id + "/registros").with(httpBasic("paciente", SENHA))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mvc.perform(post("/pacientes").with(httpBasic("paciente", SENHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"X\",\"dataNascimento\":\"2000-01-01\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void notaNaoFicaLegivelNoBancoEMedicoLeDecifrada() throws Exception {
        long id = criarPaciente(null);
        registrarNota(id, "Segredo clinico ABC");

        for (RegistroClinico r : registros.findAll()) {
            if (r.getNotaCifrada() != null) {
                assertFalse(r.getNotaCifrada().contains("Segredo"));
            }
        }
        assertTrue(registros.findAll().stream().anyMatch(r -> r.getNotaCifrada() != null));

        mvc.perform(get("/pacientes/" + id + "/historico").with(httpBasic("medico", SENHA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nota").value("Segredo clinico ABC"));
    }

    @Test
    void pacienteVeSoOProprioHistoricoSemNotas() throws Exception {
        long meu = criarPaciente("paciente");
        long outro = criarPaciente(null);
        registrarNota(meu, "Nota privada QWE");

        mvc.perform(get("/pacientes/" + meu + "/historico").with(httpBasic("paciente", SENHA)))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Nota privada"))))
                .andExpect(jsonPath("$[0].titulo").value("Glicemia"));
        mvc.perform(get("/pacientes/" + outro + "/historico").with(httpBasic("paciente", SENHA)))
                .andExpect(status().isForbidden());
    }

    @Test
    void sinalCriticoGeraAlertaComJustificativaEApareceNaLista() throws Exception {
        long id = criarPaciente(null);
        mvc.perform(post("/pacientes/" + id + "/sinais").with(httpBasic("recepcao", SENHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"saturacaoO2\":85,\"frequenciaCardiaca\":80}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.alertas", hasSize(1)))
                .andExpect(jsonPath("$.alertas[0].severidade").value("ALTA"))
                .andExpect(jsonPath("$.alertas[0].justificativa").value(containsString("85")));

        mvc.perform(get("/alertas").param("pacienteId", String.valueOf(id)).with(httpBasic("medico", SENHA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void sinalNormalNaoGeraAlerta() throws Exception {
        long id = criarPaciente(null);
        mvc.perform(post("/pacientes/" + id + "/sinais").with(httpBasic("recepcao", SENHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"saturacaoO2\":98,\"frequenciaCardiaca\":75,\"temperaturaC\":36.6}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.alertas", hasSize(0)));
    }

    @Test
    void entradasInvalidasRetornam400ComMensagem() throws Exception {
        long id = criarPaciente(null);
        mvc.perform(post("/pacientes/" + id + "/sinais").with(httpBasic("recepcao", SENHA))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"saturacaoO2\":150}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalhes[0]").value(containsString("saturacaoO2")));
        mvc.perform(post("/pacientes/" + id + "/sinais").with(httpBasic("recepcao", SENHA))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/pacientes/999999/sinais").with(httpBasic("recepcao", SENHA))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"saturacaoO2\":95}"))
                .andExpect(status().isNotFound());
    }
}
