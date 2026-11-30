package com.health.prontuario.service;

import com.health.prontuario.dto.RegistroRequest;
import com.health.prontuario.dto.RegistroResponse;
import com.health.prontuario.model.*;
import com.health.prontuario.repository.RegistroClinicoRepository;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistroService {

    private final PacienteService pacienteService;
    private final RegistroClinicoRepository registros;
    private final CryptoService cripto;

    public RegistroService(PacienteService pacienteService, RegistroClinicoRepository registros,
                           CryptoService cripto) {
        this.pacienteService = pacienteService;
        this.registros = registros;
        this.cripto = cripto;
    }

    @Transactional
    public RegistroResponse criar(Long pacienteId, RegistroRequest req, String responsavel) {
        Paciente p = pacienteService.buscar(pacienteId);
        String nota = (req.nota() == null || req.nota().isBlank()) ? null : cripto.cifrar(req.nota());

        RegistroClinico r = switch (req.tipo()) {
            case EXAME -> {
                if (req.unidade() == null || req.unidade().isBlank()) {
                    throw new IllegalArgumentException("Informe a unidade do resultado do exame");
                }
                yield new Exame(p, responsavel, nota, req.titulo(), req.detalhe(), req.unidade());
            }
            case RECEITA -> new Receita(p, responsavel, nota, req.titulo(), req.detalhe());
            case ATENDIMENTO -> new Atendimento(p, responsavel, nota, req.titulo(), req.detalhe());
        };
        return RegistroResponse.de(registros.save(r), req.nota());
    }

    /**
     * MEDICO: tudo, com notas decifradas. PACIENTE: apenas o próprio histórico,
     * somente exames e atendimentos, sem notas clínicas.
     */
    @Transactional(readOnly = true)
    public List<RegistroResponse> historico(Long pacienteId, boolean medico, String login) {
        Paciente p = pacienteService.buscar(pacienteId);
        if (!medico && !login.equals(p.getUsuario())) {
            throw new AccessDeniedException("Acesso restrito ao próprio histórico");
        }
        return registros.findByPacienteIdOrderByCriadoEmDesc(pacienteId).stream()
                .filter(r -> medico || r.isVisivelAoPaciente())
                .map(r -> RegistroResponse.de(r,
                        medico && r.getNotaCifrada() != null ? cripto.decifrar(r.getNotaCifrada()) : null))
                .toList();
    }
}
