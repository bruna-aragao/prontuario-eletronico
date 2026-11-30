package com.health.prontuario.service;

import com.health.prontuario.dto.AlertaResponse;
import com.health.prontuario.model.Alerta;
import com.health.prontuario.repository.AlertaRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AlertaService {

    private final AlertaRepository alertas;

    public AlertaService(AlertaRepository alertas) {
        this.alertas = alertas;
    }

    @Transactional(readOnly = true)
    public List<AlertaResponse> listar(Long pacienteId) {
        List<Alerta> lista = (pacienteId == null)
                ? alertas.findAllByOrderByCriadoEmDesc()
                : alertas.findByPacienteIdOrderByCriadoEmDesc(pacienteId);
        return lista.stream().map(AlertaResponse::de).toList();
    }
}
