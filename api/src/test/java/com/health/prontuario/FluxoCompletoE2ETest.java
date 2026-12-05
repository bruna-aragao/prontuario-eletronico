package com.health.prontuario;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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

/**
 * Teste completo ponta a ponta (E2E) validando todos os fluxos de entrada,
 * edição de perfil apenas com o nome, prontuário completo, portal do paciente e exceções amigáveis.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FluxoCompletoE2ETest {

    private static final String SENHA = "Senha@Test123";
    private static final byte[] PDF = "%PDF-1.4 exame fluxo e2e".getBytes(StandardCharsets.US_ASCII);

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper om;

    @Test
    void fluxoCompletoRecepcaoMedicoPacienteEExcecoesAmigaveis() throws Exception {
        // 1. Paciente realiza autocadastro no Portal
        String cadJson = """
                {
                  "nome": "Mariana Costa",
                  "dataNascimento": "1994-09-20",
                  "login": "mariana.e2e",
                  "senha": "Segredo@E2E123"
                }
                """;
        String cadResp = mvc.perform(post("/auth/registrar-paciente")
                        .contentType(MediaType.APPLICATION_JSON).content(cadJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.perfil").value("PACIENTE"))
                .andReturn().getResponse().getContentAsString();
        long pacienteId = om.readTree(cadResp).get("pacienteId").asLong();

        // 2. Paciente edita apenas o nome via PUT /me (demais campos vazios/ausentes -> deve funcionar!)
        mvc.perform(put("/me").with(httpBasic("mariana.e2e", "Segredo@E2E123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nomeExibicao\":\"Mariana Costa Silva\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nomeExibicao").value("Mariana Costa Silva"));

        // 3. Médico registra alergias e tipo sanguíneo
        mvc.perform(put("/pacientes/" + pacienteId + "/dados-clinicos").with(httpBasic("arthur", SENHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipoSanguineo\":\"A+\",\"alergias\":\"Sulfa\",\"comorbidades\":\"Rinite\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alergias").value("Sulfa"));

        // 4. Médico registra sinais vitais completos (PA alta + Peso/Altura -> gera alerta e calcula IMC)
        mvc.perform(post("/pacientes/" + pacienteId + "/sinais").with(httpBasic("arthur", SENHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"frequenciaCardiaca\":88,\"saturacaoO2\":97,\"temperaturaC\":36.8,\"pressaoSistolica\":150,\"pressaoDiastolica\":95,\"pesoKg\":68.0,\"alturaCm\":170.0}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.alertas", hasSize(1)))
                .andExpect(jsonPath("$.alertas[0].regra").value("PRESSAO_ARTERIAL"));

        // 5. Médico registra exame com PDF cifrado, receita e atendimento
        String exameJson = "{\"tipo\":\"EXAME\",\"titulo\":\"Raio-X Tórax\",\"detalhe\":\"Sem alterações\",\"unidade\":\"imagem\",\"nota\":\"Nota secreta E2E\"}";
        mvc.perform(multipart("/pacientes/" + pacienteId + "/registros")
                        .file(new MockMultipartFile("registro", "", "application/json", exameJson.getBytes(StandardCharsets.UTF_8)))
                        .file(new MockMultipartFile("anexo", "rx.pdf", "application/pdf", PDF))
                        .with(httpBasic("arthur", SENHA)))
                .andExpect(status().isCreated());

        mvc.perform(post("/pacientes/" + pacienteId + "/registros").with(httpBasic("arthur", SENHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"RECEITA\",\"titulo\":\"Loratadina 10mg\",\"detalhe\":\"1 comp ao dia\"}"))
                .andExpect(status().isCreated());

        // 6. Recepção agenda retorno
        LocalDateTime amanha = LocalDateTime.now().plusHours(12).withNano(0);
        mvc.perform(post("/agendamentos").with(httpBasic("bruna", SENHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pacienteId\":" + pacienteId + ",\"tipo\":\"CONSULTA\",\"descricao\":\"Retorno Clínico\",\"dataHora\":\"" + amanha + "\"}"))
                .andExpect(status().isCreated());

        // 7. Paciente consulta seu portal completo (vê exame + receita sem nota, sinais com IMC e agenda)
        mvc.perform(get("/pacientes/" + pacienteId + "/historico").with(httpBasic("mariana.e2e", "Segredo@E2E123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(content().string(not(containsString("Nota secreta E2E"))));

        mvc.perform(get("/pacientes/" + pacienteId + "/sinais").with(httpBasic("mariana.e2e", "Segredo@E2E123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].imc").value(23.5));

        mvc.perform(get("/agendamentos").with(httpBasic("mariana.e2e", "Segredo@E2E123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].descricao").value("Retorno Clínico"));

        // 7b. Paciente agenda consulta para si mesmo e cancela (bloqueia agendar para terceiro)
        LocalDateTime proprioHorario = LocalDateTime.now().plusDays(4).withNano(0);
        String agPacJson = mvc.perform(post("/agendamentos").with(httpBasic("mariana.e2e", "Segredo@E2E123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pacienteId\":" + pacienteId + ",\"tipo\":\"CONSULTA\",\"descricao\":\"Check-up Geral\",\"dataHora\":\"" + proprioHorario + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("AGENDADO"))
                .andReturn().getResponse().getContentAsString();
        long proprioAgId = om.readTree(agPacJson).get("id").asLong();

        mvc.perform(post("/agendamentos").with(httpBasic("mariana.e2e", "Segredo@E2E123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pacienteId\":" + (pacienteId + 1) + ",\"tipo\":\"CONSULTA\",\"descricao\":\"Outro Paciente\",\"dataHora\":\"" + proprioHorario.plusHours(1) + "\"}"))
                .andExpect(status().isForbidden());

        mvc.perform(patch("/agendamentos/" + proprioAgId + "/cancelar").with(httpBasic("mariana.e2e", "Segredo@E2E123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADO"));

        // 8. Validação amigável ao enviar autocadastro incompleto + método HTTP não suportado (405)
        mvc.perform(post("/auth/registrar-paciente")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"\",\"senha\":\"123\",\"nome\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value(containsString("Dados inválidos")));

        mvc.perform(delete("/agendamentos").with(httpBasic("bruna", SENHA)))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.mensagem").value(containsString("Reinicie a API")));

        // 9. Validações clínicas/segurança extras: vínculo com login da equipe e PA invertida
        mvc.perform(post("/pacientes").with(httpBasic("bruna", SENHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Teste Equipe\",\"dataNascimento\":\"1990-01-01\",\"usuario\":\"Arthur \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value(containsString("colaborador da equipe")));

        mvc.perform(post("/pacientes/" + pacienteId + "/sinais").with(httpBasic("arthur", SENHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pressaoSistolica\":90,\"pressaoDiastolica\":130}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value(containsString("sistólica deve ser maior")));
    }
}
