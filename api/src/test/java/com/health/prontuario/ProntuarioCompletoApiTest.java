package com.health.prontuario;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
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
class ProntuarioCompletoApiTest {

    private static final String SENHA = "Senha@Test123";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper om;

    @Test
    void autocadastroPacienteCriaContaExclusivamentePacienteEEditaProprioPerfil() throws Exception {
        String reg = """
                {
                  "nome": "Clara Paciente",
                  "dataNascimento": "1995-07-15",
                  "email": "clara@exemplo.com",
                  "telefone": "(79) 99999-0000",
                  "login": "clara.p",
                  "senha": "Segredo@Clara123"
                }
                """;
        String resp = mvc.perform(post("/auth/registrar-paciente")
                        .contentType(MediaType.APPLICATION_JSON).content(reg))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.login").value("clara.p"))
                .andExpect(jsonPath("$.perfil").value("PACIENTE"))
                .andReturn().getResponse().getContentAsString();

        long pacienteId = om.readTree(resp).get("pacienteId").asLong();

        // Verifica que o perfil não consegue se promover nem acessar rota de recepção/médico
        mvc.perform(post("/pacientes").with(httpBasic("clara.p", "Segredo@Clara123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Fake\",\"dataNascimento\":\"1990-01-01\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // Atualiza próprio perfil via PUT /me
        String update = """
                {
                  "nomeExibicao": "Clara M. Paciente",
                  "email": "clara.novo@exemplo.com",
                  "telefone": "(79) 98888-1111",
                  "contatoEmergencia": "Carlos (79) 97777-2222",
                  "endereco": "Rua das Flores, 100"
                }
                """;
        mvc.perform(put("/me").with(httpBasic("clara.p", "Segredo@Clara123"))
                        .contentType(MediaType.APPLICATION_JSON).content(update))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nomeExibicao").value("Clara M. Paciente"))
                .andExpect(jsonPath("$.email").value("clara.novo@exemplo.com"))
                .andExpect(jsonPath("$.contatoEmergencia").value("Carlos (79) 97777-2222"))
                .andExpect(jsonPath("$.pacienteId").value(pacienteId));
    }

    @Test
    void pacienteVePropriasReceitasSinaisEAgendamentosSemNotasEMedicoAtualizaAlergias() throws Exception {
        String reg = """
                {
                  "nome": "Lucas Silva",
                  "dataNascimento": "1992-03-10",
                  "login": "lucas.silva",
                  "senha": "Senha@Test123"
                }
                """;
        String regResp = mvc.perform(post("/auth/registrar-paciente")
                        .contentType(MediaType.APPLICATION_JSON).content(reg))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long lucasId = om.readTree(regResp).get("pacienteId").asLong();

        // Médico registra alergias/tipo sanguíneo
        mvc.perform(put("/pacientes/" + lucasId + "/dados-clinicos").with(httpBasic("arthur", SENHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipoSanguineo\":\"O+\",\"alergias\":\"Dipirona\",\"comorbidades\":\"Asma leve\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alergias").value("Dipirona"));

        // Médico registra receita com nota clínica confidencial
        mvc.perform(post("/pacientes/" + lucasId + "/registros").with(httpBasic("arthur", SENHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"RECEITA\",\"titulo\":\"Paracetamol 750mg\",\"detalhe\":\"1 comp 8/8h\",\"nota\":\"Evitar AINEs\"}"))
                .andExpect(status().isCreated());

        // Médico registra sinais com pressão arterial alta e peso/altura
        mvc.perform(post("/pacientes/" + lucasId + "/sinais").with(httpBasic("arthur", SENHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"frequenciaCardiaca\":82,\"saturacaoO2\":98,\"temperaturaC\":36.7,\"pressaoSistolica\":185,\"pressaoDiastolica\":110,\"pesoKg\":70.0,\"alturaCm\":175.0}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.alertas", hasSize(1)))
                .andExpect(jsonPath("$.alertas[0].regra").value("PRESSAO_ARTERIAL"))
                .andExpect(jsonPath("$.alertas[0].severidade").value("ALTA"));

        // Recepção agenda consulta para Lucas e outra para paciente diferente
        LocalDateTime amanha = LocalDateTime.now().plusDays(1).withNano(0);
        mvc.perform(post("/agendamentos").with(httpBasic("bruna", SENHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pacienteId\":" + lucasId + ",\"tipo\":\"CONSULTA\",\"descricao\":\"Clínica Médica\",\"dataHora\":\"" + amanha + "\"}"))
                .andExpect(status().isCreated());

        // Lucas consulta seu próprio histórico (vê receita, não vê nota confidencial), seus sinais (vê IMC) e sua agenda
        mvc.perform(get("/pacientes/" + lucasId + "/historico").with(httpBasic("lucas.silva", SENHA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].titulo").value("Paracetamol 750mg"))
                .andExpect(content().string(not(containsString("Evitar AINEs"))));

        mvc.perform(get("/pacientes/" + lucasId + "/sinais").with(httpBasic("lucas.silva", SENHA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].pressaoSistolica").value(185))
                .andExpect(jsonPath("$[0].imc").value(22.9));

        mvc.perform(get("/agendamentos").with(httpBasic("lucas.silva", SENHA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].pacienteId").value(lucasId))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }
}
