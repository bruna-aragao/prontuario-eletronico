package com.health.prontuario.service;

import com.health.prontuario.dto.AlertaResponse;
import com.health.prontuario.dto.SinalRequest;
import com.health.prontuario.dto.SinalResponse;
import com.health.prontuario.model.Alerta;
import com.health.prontuario.model.Paciente;
import com.health.prontuario.model.SinalVital;
import com.health.prontuario.regra.RegraAlerta;
import com.health.prontuario.repository.AlertaRepository;
import com.health.prontuario.repository.SinalVitalRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SinalService {

    private final PacienteService pacienteService;
    private final SinalVitalRepository sinais;
    private final AlertaRepository alertas;
    private final List<RegraAlerta> regras;

    public SinalService(PacienteService pacienteService, SinalVitalRepository sinais,
                        AlertaRepository alertas, List<RegraAlerta> regras) {
        this.pacienteService = pacienteService;
        this.sinais = sinais;
        this.alertas = alertas;
        this.regras = regras;
    }

    /** Registra a leitura e aplica todas as regras na hora (alerta síncrono, bem abaixo de 5 s). */
    @Transactional
    public SinalResponse registrar(Long pacienteId, SinalRequest req, String autor) {
        if (req.frequenciaCardiaca() == null && req.saturacaoO2() == null && req.temperaturaC() == null) {
            throw new IllegalArgumentException("Informe ao menos um sinal vital");
        }
        Paciente p = pacienteService.buscar(pacienteId);
        Instant quando = req.medidoEm() != null ? req.medidoEm() : Instant.now();
        SinalVital s = sinais.save(new SinalVital(p, req.frequenciaCardiaca(), req.saturacaoO2(),
                req.temperaturaC(), quando, autor));

        List<AlertaResponse> gerados = new ArrayList<>();
        for (RegraAlerta regra : regras) {
            regra.avaliar(s).ifPresent(res -> {
                Alerta a = alertas.save(new Alerta(p, s, regra.nome(), res.severidade(), res.justificativa()));
                gerados.add(AlertaResponse.de(a));
            });
        }
        return new SinalResponse(s.getId(), p.getId(), s.getMedidoEm(), gerados);
    }
}
