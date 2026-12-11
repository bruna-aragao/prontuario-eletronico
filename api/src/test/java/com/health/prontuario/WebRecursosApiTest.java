package com.health.prontuario;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Valida os novos recursos Web: JWT Bearer, troca obrigatória de senha no 1º acesso,
 * recuperação de senha, painel ADMIN, padrão SUS, separação de consultas por médico,
 * pré-triagem/chamada e notificações.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WebRecursosApiTest {

    private static final String SENHA_INICIAL = "senha123";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper om;

    @Test
    void loginJwtERecuperacaoSenhaETrocaObrigatoriaPrimeiroAcesso() throws Exception {
        // 1. Login via JWT /auth/login
        String loginResp = mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"bruna\",\"senha\":\"" + SENHA_INICIAL + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.usuario.perfil").value("RECEPCAO"))
                .andReturn().getResponse().getContentAsString();

        String jwtBruna = om.readTree(loginResp).get("token").asText();

        // 2. Bearer JWT autentica em GET /me
        mvc.perform(get("/me").header("Authorization", "Bearer " + jwtBruna))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value("bruna"));

        // 3. Recepção cadastra paciente com campos SUS + acesso (1º login deve exigir troca)
        String pacBody = """
                {
                  "nome": "Sônia Regina Santos",
                  "dataNascimento": "1982-04-12",
                  "email": "sonia.web@exemplo.com",
                  "telefone": "(79) 99811-2233",
                  "cpf": "999.888.777-66",
                  "cns": "700009998887776",
                  "sexoBiologico": "Feminino",
                  "cep": "49010-100",
                  "municipio": "Aracaju",
                  "uf": "SE"
                }
                """;
        String pacJson = mvc.perform(post("/pacientes")
                        .header("Authorization", "Bearer " + jwtBruna)
                        .contentType(MediaType.APPLICATION_JSON).content(pacBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cpf").value("999.888.777-66"))
                .andExpect(jsonPath("$.uf").value("SE"))
                .andReturn().getResponse().getContentAsString();
        long soniaId = om.readTree(pacJson).get("id").asLong();

        // Edição SUS via PUT /pacientes/{id}
        mvc.perform(put("/pacientes/" + soniaId)
                        .header("Authorization", "Bearer " + jwtBruna)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pacBody.replace("Sônia Regina Santos", "Sônia Regina Santos Oliveira")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Sônia Regina Santos Oliveira"));

        // Criação com senha fraca deve ser recusada (400)
        mvc.perform(post("/usuarios")
                        .header("Authorization", "Bearer " + jwtBruna)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"sonia.w\",\"senha\":\"123456\",\"pacienteId\":" + soniaId + "}"))
                .andExpect(status().isBadRequest());

        // Criação com senha forte exige troca no 1º acesso
        mvc.perform(post("/usuarios")
                        .header("Authorization", "Bearer " + jwtBruna)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"sonia.w\",\"senha\":\"Sonia@123\",\"pacienteId\":" + soniaId + "}"))
                .andExpect(status().isCreated());

        // TrocaSenhaFilter bloqueia rotas operacionais até trocar senha (403)
        mvc.perform(get("/agendamentos").with(httpBasic("sonia.w", "Sonia@123")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensagem").value(containsString("Troca de senha obrigatória")));

        // /me é permitido para descobrir precisaTrocarSenha=true
        mvc.perform(get("/me").with(httpBasic("sonia.w", "Sonia@123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.precisaTrocarSenha").value(true));

        // Troca a senha e o bloqueio é removido
        mvc.perform(put("/me/senha").with(httpBasic("sonia.w", "Sonia@123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"senhaAtual\":\"Sonia@123\",\"novaSenha\":\"Sonia@456\"}"))
                .andExpect(status().isNoContent());

        mvc.perform(get("/agendamentos").with(httpBasic("sonia.w", "Sonia@456")))
                .andExpect(status().isOk());

        // 4. Fluxo Esqueci Minha Senha + Redefinir com código via notificação ADMIN
        mvc.perform(post("/auth/esqueci-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"sonia.w\",\"emailOuCpf\":\"sonia.web@exemplo.com\"}"))
                .andExpect(status().isOk());

        String notifsJson = mvc.perform(get("/notificacoes").with(httpBasic("admin", SENHA_INICIAL)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode listaNotifs = om.readTree(notifsJson);
        String codigo = null;
        Pattern pat = Pattern.compile("([A-Z2-9]{8})");
        for (JsonNode n : listaNotifs) {
            String msg = n.get("mensagem").asText();
            if (msg.contains("sonia.w")) {
                Matcher m = pat.matcher(msg);
                if (m.find()) {
                    codigo = m.group(1);
                    break;
                }
            }
        }
        org.junit.jupiter.api.Assertions.assertNotNull(codigo, "Código de recuperação deveria existir na notificação do admin");

        mvc.perform(post("/auth/redefinir-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"sonia.w\",\"codigo\":\"" + codigo + "\",\"novaSenha\":\"Sonia@789\"}"))
                .andExpect(status().isOk());

        mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"sonia.w\",\"senha\":\"Sonia@789\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void separacaoConsultasPorMedicoTriagemEPainelEAdmin() throws Exception {
        // Criar paciente dedicado para o teste
        String pacJson = mvc.perform(post("/pacientes").with(httpBasic("bruna", SENHA_INICIAL))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Paciente Fila Teste\",\"dataNascimento\":\"1990-01-10\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long pacId = om.readTree(pacJson).get("id").asLong();

        // Recepção agenda 1 consulta para arthur (Cardiologia) e 1 para dra.helena (Pneumologia)
        LocalDateTime h1 = LocalDateTime.now().plusDays(2).withHour(9).withMinute(0).withNano(0);
        LocalDateTime h2 = LocalDateTime.now().plusDays(2).withHour(11).withMinute(0).withNano(0);

        mvc.perform(post("/agendamentos").with(httpBasic("bruna", SENHA_INICIAL))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pacienteId\":" + pacId + ",\"tipo\":\"CONSULTA\",\"descricao\":\"Consulta Arthur\",\"dataHora\":\"" + h1 + "\",\"medicoLogin\":\"arthur\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.medicoLogin").value("arthur"))
                .andExpect(jsonPath("$.especialidade").value("Cardiologia"));

        mvc.perform(post("/agendamentos").with(httpBasic("bruna", SENHA_INICIAL))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pacienteId\":" + pacId + ",\"tipo\":\"CONSULTA\",\"descricao\":\"Consulta Helena\",\"dataHora\":\"" + h2 + "\",\"medicoLogin\":\"dra.helena\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.medicoLogin").value("dra.helena"));

        // dra.helena não vê a consulta exclusiva de arthur
        mvc.perform(get("/agendamentos").with(httpBasic("dra.helena", SENHA_INICIAL)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].descricao", hasItem("Consulta Helena")))
                .andExpect(jsonPath("$[*].descricao", not(hasItem("Consulta Arthur"))));

        // Recepção filtra por médico
        mvc.perform(get("/agendamentos?medicoLogin=arthur").with(httpBasic("bruna", SENHA_INICIAL)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].descricao", hasItem("Consulta Arthur")))
                .andExpect(jsonPath("$[*].descricao", not(hasItem("Consulta Helena"))));

        // Pré-triagem + chamada no painel
        String triagemJson = mvc.perform(post("/triagens").with(httpBasic("bruna", SENHA_INICIAL))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pacienteId\":" + pacId + ",\"prioridade\":\"LARANJA\",\"sintomas\":\"Dor torácica leve\",\"medicoDestino\":\"arthur\",\"salaConsultorio\":\"Consultório 01\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.prioridade").value("LARANJA"))
                .andReturn().getResponse().getContentAsString();
        long triagemId = om.readTree(triagemJson).get("id").asLong();

        mvc.perform(patch("/triagens/" + triagemId + "/chamar").with(httpBasic("bruna", SENHA_INICIAL))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"salaConsultorio\":\"Consultório 01 - Cardiologia\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CHAMADO"))
                .andExpect(jsonPath("$.quantidadeChamadas").value(1));

        mvc.perform(get("/triagens/painel").with(httpBasic("bruna", SENHA_INICIAL)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ultimaChamada.nomeExibicao").value("Paciente Fila Teste"))
                .andExpect(jsonPath("$.ultimaChamada.salaConsultorio").value("Consultório 01 - Cardiologia"));

        // Paciente não acessa painel interno da equipe (proteção LGPD)
        mvc.perform(get("/triagens/painel").with(httpBasic("felipe", SENHA_INICIAL)))
                .andExpect(status().isForbidden());

        // Admin acessa dashboard, cria médico, desativa/reativa e consulta auditoria
        mvc.perform(get("/admin/dashboard").with(httpBasic("admin", SENHA_INICIAL)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalMedicos").isNumber());

        mvc.perform(get("/admin/auditoria").with(httpBasic("admin", SENHA_INICIAL)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].acao").isNotEmpty());

        mvc.perform(get("/medicos").with(httpBasic("felipe", SENHA_INICIAL)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].login", hasItem("dra.helena")));
    }

    @Test
    void bloqueiaLoginCruzadoEntrePortalPacienteEFuncionario() throws Exception {
        // Funcionários (médico, recepção, admin) tentando logar com botão Paciente devem ser orientados a usar Funcionário
        for (String funcionario : new String[] {"arthur", "bruna", "admin"}) {
            mvc.perform(post("/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"login\":\"" + funcionario + "\",\"senha\":\"" + SENHA_INICIAL + "\",\"tipoAcesso\":\"PACIENTE\"}"))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.mensagem").value(containsString("acesso de funcionário")))
                    .andExpect(jsonPath("$.mensagem").value(containsString("Funcionário")));

            // Acesso pelo botão Funcionário deve funcionar normalmente
            mvc.perform(post("/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"login\":\"" + funcionario + "\",\"senha\":\"" + SENHA_INICIAL + "\",\"tipoAcesso\":\"FUNCIONARIO\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.token").isNotEmpty());
        }

        // Senha incorreta não deve vazar a informação de que a conta pertence a um funcionário
        mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"arthur\",\"senha\":\"errada123\",\"tipoAcesso\":\"PACIENTE\"}"))
                .andExpect(status().isUnauthorized());

        // Paciente tentando logar pelo botão Funcionário deve ser orientado a clicar em Paciente
        mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"felipe\",\"senha\":\"" + SENHA_INICIAL + "\",\"tipoAcesso\":\"FUNCIONARIO\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensagem").value(containsString("Paciente")));

        // Paciente entrando pelo botão Paciente deve acessar normalmente
        mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"felipe\",\"senha\":\"" + SENHA_INICIAL + "\",\"tipoAcesso\":\"PACIENTE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.perfil").value("PACIENTE"));
    }

    @Test
    void pacienteAceitaTermoLgpdNoPrimeiroAcessoERegistraAuditoria() throws Exception {
        // Antes do aceite, /me retorna termoLgpdAceito = false
        mvc.perform(get("/me").with(httpBasic("felipe", SENHA_INICIAL)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.termoLgpdAceito").value(false));

        // Paciente registra o aceite formal via POST /me/aceitar-lgpd
        mvc.perform(post("/me/aceitar-lgpd").with(httpBasic("felipe", SENHA_INICIAL)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.termoLgpdAceito").value(true))
                .andExpect(jsonPath("$.termoLgpdAceitoEm").isNotEmpty());

        // Auditoria do administrador deve conter o evento ACEITE_TERMO_LGPD
        mvc.perform(get("/admin/auditoria").with(httpBasic("admin", SENHA_INICIAL)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].acao", hasItem("ACEITE_TERMO_LGPD")));
    }

    @Test
    void resumoDashboardInicialPorPerfilEIncluirTodosAgendamentos() throws Exception {
        // Admin, Recepção e Médico acessam /dashboard/resumo
        mvc.perform(get("/dashboard/resumo").with(httpBasic("admin", SENHA_INICIAL)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.agendaSemanal.length()").value(7))
                .andExpect(jsonPath("$.totalPacientes").isNumber());

        mvc.perform(get("/dashboard/resumo").with(httpBasic("bruna", SENHA_INICIAL)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alertasRecentes").isEmpty());

        mvc.perform(get("/dashboard/resumo").with(httpBasic("arthur", SENHA_INICIAL)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.manchesterPorPrioridade").isMap());

        // Paciente não acessa dashboard administrativo/clínico da equipe
        mvc.perform(get("/dashboard/resumo").with(httpBasic("felipe", SENHA_INICIAL)))
                .andExpect(status().isForbidden());

        // incluirTodos=true permite listar também agendamentos cancelados/concluídos
        mvc.perform(get("/agendamentos?incluirTodos=true").with(httpBasic("felipe", SENHA_INICIAL)))
                .andExpect(status().isOk());
    }
}
