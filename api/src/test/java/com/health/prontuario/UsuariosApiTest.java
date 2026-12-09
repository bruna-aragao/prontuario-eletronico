package com.health.prontuario;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.health.prontuario.model.Usuario;
import com.health.prontuario.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** Contas reais: carga inicial, criação do acesso do paciente e troca de senha. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UsuariosApiTest {

    private static final String SENHA = "senha123";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper om;
    @Autowired UsuarioRepository usuarios;

    private long novoPaciente(String nome) throws Exception {
        String json = mvc.perform(post("/pacientes").with(httpBasic("bruna", SENHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"" + nome + "\",\"dataNascimento\":\"1985-03-02\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return om.readTree(json).get("id").asLong();
    }

    private String corpoUsuario(String login, String senha, long pacienteId) {
        return "{\"login\":\"" + login + "\",\"senha\":\"" + senha + "\",\"pacienteId\":" + pacienteId + "}";
    }

    @Test
    void cargaInicialCriaTresPerfisComSenhaEmHash() throws Exception {
        Usuario bruna = usuarios.findByLogin("bruna").orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals("RECEPCAO", bruna.getPerfil().name());
        org.junit.jupiter.api.Assertions.assertEquals("MEDICO", usuarios.findByLogin("arthur").orElseThrow().getPerfil().name());
        org.junit.jupiter.api.Assertions.assertEquals("PACIENTE", usuarios.findByLogin("felipe").orElseThrow().getPerfil().name());
        org.junit.jupiter.api.Assertions.assertNotEquals(SENHA, bruna.getSenhaHash());
        org.junit.jupiter.api.Assertions.assertTrue(bruna.getSenhaHash().startsWith("$2"));
    }

    @Test
    void loginComSenhaErradaOuUsuarioInexistenteRetorna401() throws Exception {
        mvc.perform(get("/me").with(httpBasic("bruna", "errada"))).andExpect(status().isUnauthorized());
        mvc.perform(get("/me").with(httpBasic("ninguem", SENHA))).andExpect(status().isUnauthorized());
    }

    @Test
    void loginIgnoraMaiusculas() throws Exception {
        mvc.perform(get("/me").with(httpBasic("ARTHUR", SENHA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value("arthur"));
    }

    @Test
    void recepcaoCriaAcessoDoPacienteEEleEntra() throws Exception {
        long id = novoPaciente("Marta Souza");
        mvc.perform(post("/usuarios").with(httpBasic("bruna", SENHA)).contentType(MediaType.APPLICATION_JSON)
                        .content(corpoUsuario("marta", "Minha@123", id)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.perfil").value("PACIENTE"))
                .andExpect(jsonPath("$.pacienteId").value(id))
                .andExpect(content().string(not(containsString("Minha@123"))));
        mvc.perform(get("/me").with(httpBasic("marta", "Minha@123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pacienteId").value(id));
    }

    @Test
    void criarAcessoRecusaLoginRepetidoSenhaCurtaEPacienteInexistente() throws Exception {
        long id = novoPaciente("Rui Lima");
        mvc.perform(post("/usuarios").with(httpBasic("bruna", SENHA)).contentType(MediaType.APPLICATION_JSON)
                        .content(corpoUsuario("arthur", "Outra@123", id)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value(containsString("já está em uso")));
        mvc.perform(post("/usuarios").with(httpBasic("bruna", SENHA)).contentType(MediaType.APPLICATION_JSON)
                        .content(corpoUsuario("rui", "123", id)))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/usuarios").with(httpBasic("bruna", SENHA)).contentType(MediaType.APPLICATION_JSON)
                        .content(corpoUsuario("Rui Lima", "UmaSenha@123", id)))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/usuarios").with(httpBasic("bruna", SENHA)).contentType(MediaType.APPLICATION_JSON)
                        .content(corpoUsuario("fantasma", "UmaSenha@123", 999999)))
                .andExpect(status().isNotFound());
    }

    @Test
    void soARecepcaoCriaAcessos() throws Exception {
        long id = novoPaciente("Lia Costa");
        mvc.perform(post("/usuarios").with(httpBasic("arthur", SENHA)).contentType(MediaType.APPLICATION_JSON)
                        .content(corpoUsuario("lia", "UmaSenha@123", id)))
                .andExpect(status().isForbidden());
        mvc.perform(post("/usuarios").with(httpBasic("felipe", SENHA)).contentType(MediaType.APPLICATION_JSON)
                        .content(corpoUsuario("lia", "UmaSenha@123", id)))
                .andExpect(status().isForbidden());
    }

    @Test
    void trocaDeSenhaFuncionaERecusaSenhaAtualErrada() throws Exception {
        long id = novoPaciente("Teo Alves");
        mvc.perform(post("/usuarios").with(httpBasic("bruna", SENHA)).contentType(MediaType.APPLICATION_JSON)
                        .content(corpoUsuario("teo", "Antiga@123", id)))
                .andExpect(status().isCreated());

        mvc.perform(put("/me/senha").with(httpBasic("teo", "Antiga@123")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"senhaAtual\":\"errada\",\"novaSenha\":\"NovaSenha@1\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value(containsString("senha atual")));
        mvc.perform(put("/me/senha").with(httpBasic("teo", "Antiga@123")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"senhaAtual\":\"Antiga@123\",\"novaSenha\":\"abc\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/me/senha").with(httpBasic("teo", "Antiga@123")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"senhaAtual\":\"Antiga@123\",\"novaSenha\":\"NovaSenha@1\"}"))
                .andExpect(status().isNoContent());

        mvc.perform(get("/me").with(httpBasic("teo", "Antiga@123"))).andExpect(status().isUnauthorized());
        mvc.perform(get("/me").with(httpBasic("teo", "NovaSenha@1"))).andExpect(status().isOk());
    }
}
