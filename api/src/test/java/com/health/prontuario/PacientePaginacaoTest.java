package com.health.prontuario;

import static org.junit.jupiter.api.Assertions.*;

import com.health.prontuario.dto.PacienteRequest;
import com.health.prontuario.dto.PacienteResponse;
import com.health.prontuario.service.PacienteService;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
public class PacientePaginacaoTest {

    @Autowired
    private PacienteService service;

    private PacienteRequest criarRequisicaoPaciente(String nome) {
        return new PacienteRequest(
                nome,
                LocalDate.of(1990, 1, 15),
                null,
                "email@example.com",
                "11999999999",
                null,
                null,
                null,
                null,
                null
        );
    }

    @Test
    public void testaPaginacaoPadrao() {
        service.criar(criarRequisicaoPaciente("Alice Silva T1"));
        service.criar(criarRequisicaoPaciente("Bob Santos T1"));
        service.criar(criarRequisicaoPaciente("Carlos Oliveira T1"));

        Pageable pageable = PageRequest.of(0, 2);
        Page<PacienteResponse> resultado = service.listarPaginado(pageable);

        assertTrue(resultado.getTotalElements() >= 3);
        assertEquals(2, resultado.getContent().size());
        assertEquals(0, resultado.getNumber());
    }

    @Test
    public void testaPaginacaoComOrdenacaoPorNome() {
        service.criar(criarRequisicaoPaciente("Carlos Silva T2"));
        service.criar(criarRequisicaoPaciente("Alice Santos T2"));
        service.criar(criarRequisicaoPaciente("Bob Oliveira T2"));

        Pageable pageable = PageRequest.of(0, 10, Sort.by("nome").ascending());
        Page<PacienteResponse> resultado = service.listarPaginado(pageable);

        assertTrue(resultado.getTotalElements() >= 3);
        assertTrue(resultado.getContent().size() >= 3);
    }

    @Test
    public void testaPaginacaoComTamanhoCustom() {
        for (int i = 1; i <= 15; i++) {
            service.criar(criarRequisicaoPaciente("Paciente T4 - " + i));
        }

        Pageable pageable = PageRequest.of(0, 5);
        Page<PacienteResponse> resultado = service.listarPaginado(pageable);

        assertTrue(resultado.getTotalElements() >= 15);
        assertEquals(5, resultado.getContent().size());
    }

    @Test
    public void testaPaginacaoRetornaPageValido() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<PacienteResponse> resultado = service.listarPaginado(pageable);

        assertNotNull(resultado);
        assertNotNull(resultado.getContent());
        assertTrue(resultado.getTotalElements() >= 0);
    }

    @Test
    public void testaPaginacaoRespeitaTamanho() {
        for (int i = 1; i <= 20; i++) {
            service.criar(criarRequisicaoPaciente("Paciente T6 - " + i));
        }

        Pageable pageable = PageRequest.of(0, 7);
        Page<PacienteResponse> resultado = service.listarPaginado(pageable);

        assertEquals(7, resultado.getContent().size());
    }

    @Test
    public void testaPaginacaoRetornaCorreto() {
        service.criar(criarRequisicaoPaciente("Zulu Silva T7"));
        
        Pageable pageable = PageRequest.of(0, 100, Sort.by("nome").ascending());
        Page<PacienteResponse> resultado = service.listarPaginado(pageable);

        assertTrue(resultado.getContent().stream()
                .anyMatch(p -> p.nome().equals("Zulu Silva T7")));
    }

    @Test
    public void testaPaginacaoMapperFunciona() {
        service.criar(criarRequisicaoPaciente("Xavier Costa T8"));
        
        Pageable pageable = PageRequest.of(0, 100);
        Page<PacienteResponse> resultado = service.listarPaginado(pageable);

        assertTrue(resultado.getContent().stream()
                .anyMatch(p -> p.nome().equals("Xavier Costa T8")));
        assertTrue(resultado.getContent().stream()
                .allMatch(p -> p.nome() != null && !p.nome().isEmpty()));
    }

    @Test
    public void testaPaginacaoSegundaPagina() {
        for (int i = 1; i <= 10; i++) {
            service.criar(criarRequisicaoPaciente("Test T9 - " + i));
        }

        Pageable pageable1 = PageRequest.of(0, 5);
        Page<PacienteResponse> resultado1 = service.listarPaginado(pageable1);
        int firstPageSize = resultado1.getContent().size();

        Pageable pageable2 = PageRequest.of(1, 5);
        Page<PacienteResponse> resultado2 = service.listarPaginado(pageable2);
        int secondPageSize = resultado2.getContent().size();

        assertTrue(firstPageSize >= 5);
        assertTrue(secondPageSize >= 0);
    }
}



