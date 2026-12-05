package com.health.prontuario;

import static org.junit.jupiter.api.Assertions.*;

import com.health.prontuario.dto.PacienteResponse;
import com.health.prontuario.model.Paciente;
import com.health.prontuario.repository.PacienteRepository;
import com.health.prontuario.service.PacienteService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PacienteFiltrosTest {

    @Autowired
    private PacienteService service;

    @Autowired
    private PacienteRepository repository;

    @Test
    void testFiltrosPorNome() {
        var p1 = new Paciente("João Silva Filtro", LocalDate.of(1985, 5, 15), null);
        p1.atualizarDadosPessoais("João Silva Filtro", "joao.f@test.com", "11999999999", null, null);
        repository.save(p1);

        List<PacienteResponse> resultado = service.buscarComFiltros("João", null, null, null, null, null, null, null, null);
        assertTrue(resultado.stream().anyMatch(r -> r.nome().contains("João Silva Filtro")));
    }

    @Test
    void testFiltrosPorCpf() {
        var p1 = new Paciente("CPF Test", LocalDate.of(1985, 5, 15), null);
        p1.atualizarDadosPessoais("CPF Test", "cpf@test.com", "11999999999", null, null, 
                                  "99999999901", null, null, null, null, null, null);
        repository.save(p1);

        List<PacienteResponse> resultado = service.buscarComFiltros(null, "99999999901", null, null, null, null, null, null, null);
        assertEquals(1, resultado.size());
        assertEquals("CPF Test", resultado.get(0).nome());
    }

    @Test
    void testFiltrosPorEstado() {
        var p1 = new Paciente("Estado Test", LocalDate.of(1985, 5, 15), null);
        p1.atualizarDadosPessoais("Estado Test", "estado@test.com", "11999999999", null, null, 
                                  null, null, null, null, "Curitiba", "PR", null);
        repository.save(p1);

        List<PacienteResponse> resultado = service.buscarComFiltros(null, null, null, null, null, null, "PR", null, null);
        assertTrue(resultado.stream().anyMatch(r -> r.estado() != null && r.estado().equals("PR")));
    }

    @Test
    void testFiltrosPorDataNascimento() {
        var p1 = new Paciente("Data Test 1", LocalDate.of(1991, 6, 15), null);
        repository.save(p1);

        LocalDate inicio = LocalDate.of(1990, 1, 1);
        LocalDate fim = LocalDate.of(1995, 12, 31);
        List<PacienteResponse> resultado = service.buscarComFiltros(null, null, null, inicio, fim, null, null, null, null);
        assertTrue(resultado.stream().anyMatch(r -> r.nome().equals("Data Test 1")));
    }

    @Test
    void testFiltrosPorTelefone() {
        var p1 = new Paciente("Telefone Test", LocalDate.of(1985, 5, 15), null);
        p1.atualizarDadosPessoais("Telefone Test", "tel@test.com", "77888888888", null, null);
        repository.save(p1);

        List<PacienteResponse> resultado = service.buscarComFiltros(null, null, null, null, null, null, null, "778", null);
        assertTrue(resultado.stream().anyMatch(r -> r.nome().equals("Telefone Test")));
    }

    @Test
    void testFiltrosPorEmail() {
        var p1 = new Paciente("Email Test", LocalDate.of(1985, 5, 15), null);
        p1.atualizarDadosPessoais("Email Test", "emailfilter@testdomain.com", "11999999999", null, null);
        repository.save(p1);

        List<PacienteResponse> resultado = service.buscarComFiltros(null, null, null, null, null, null, null, null, "@testdomain");
        assertTrue(resultado.stream().anyMatch(r -> r.nome().equals("Email Test")));
    }

    @Test
    void testFiltrosCombinados() {
        var p1 = new Paciente("Combined Test", LocalDate.of(1991, 8, 20), null);
        p1.atualizarDadosPessoais("Combined Test", "combined@test.com", "21988888888", null, null, 
                                  "55555555501", null, null, null, "Rio de Janeiro", "RJ", null);
        repository.save(p1);

        List<PacienteResponse> resultado = service.buscarComFiltros("Combined", null, null, null, null, "Rio de Janeiro", "RJ", null, null);
        assertTrue(resultado.stream().anyMatch(r -> r.nome().equals("Combined Test")));
    }

    @Test
    void testFiltrosSemResultados() {
        List<PacienteResponse> resultado = service.buscarComFiltros("ZZZZZZZZZZZZZ", null, null, null, null, null, null, null, null);
        assertEquals(0, resultado.size());
    }
}
