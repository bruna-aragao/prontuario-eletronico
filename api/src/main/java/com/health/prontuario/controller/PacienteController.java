package com.health.prontuario.controller;

import com.health.prontuario.dto.DadosClinicosRequest;
import com.health.prontuario.dto.PacienteRequest;
import com.health.prontuario.dto.PacienteResponse;
import com.health.prontuario.service.PacienteService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/pacientes")
public class PacienteController {

    private final PacienteService service;

    public PacienteController(PacienteService service) {
        this.service = service;
    }

    @GetMapping
    public List<PacienteResponse> listar() {
        return service.listar();
    }

    @GetMapping("/pagina")
    public Page<PacienteResponse> listarPaginado(Pageable pageable) {
        return service.listarPaginado(pageable);
    }

    @GetMapping("/filtro")
    public List<PacienteResponse> buscarComFiltros(
            @RequestParam(required = false) String nome,
            @RequestParam(required = false) String cpf,
            @RequestParam(required = false) String susNumero,
            @RequestParam(required = false) LocalDate dataNascimentoInicio,
            @RequestParam(required = false) LocalDate dataNascimentoFim,
            @RequestParam(required = false) String cidade,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) String telefone,
            @RequestParam(required = false) String email) {
        return service.buscarComFiltros(nome, cpf, susNumero, dataNascimentoInicio, 
                                        dataNascimentoFim, cidade, estado, telefone, email);
    }

    @GetMapping("/{id}")
    public PacienteResponse buscar(@PathVariable Long id, Authentication auth) {
        boolean equipe = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_MEDICO")
                        || a.getAuthority().equals("ROLE_RECEPCAO"));
        return service.buscarVisao(id, equipe, auth.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PacienteResponse criar(@Valid @RequestBody PacienteRequest req) {
        return service.criar(req);
    }

    @PutMapping("/{id}/dados-clinicos")
    public PacienteResponse atualizarDadosClinicos(@PathVariable Long id,
                                                       @Valid @RequestBody DadosClinicosRequest req) {
        return service.atualizarDadosClinicos(id, req);
    }

    @PutMapping("/{id}")
    public PacienteResponse atualizar(@PathVariable Long id,
                                     @Valid @RequestBody PacienteRequest req,
                                     Authentication auth) {
        return service.atualizar(id, req, auth.getName());
    }

    @GetMapping("/{id}/completo")
    public PacienteResponse buscarCompleto(@PathVariable Long id, Authentication auth) {
        return service.buscarCompleto(id, auth.getName());
    }
}
