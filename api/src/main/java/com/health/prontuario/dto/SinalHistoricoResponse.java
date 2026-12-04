package com.health.prontuario.dto;

import com.health.prontuario.model.SinalVital;
import java.time.Instant;

public record SinalHistoricoResponse(
        Long id,
        Long pacienteId,
        Integer frequenciaCardiaca,
        Integer saturacaoO2,
        Double temperaturaC,
        Integer pressaoSistolica,
        Integer pressaoDiastolica,
        Double pesoKg,
        Double alturaCm,
        Double imc,
        Instant medidoEm,
        String registradoPor) {

    public static SinalHistoricoResponse de(SinalVital s) {
        Double imc = null;
        if (s.getPesoKg() != null && s.getAlturaCm() != null && s.getAlturaCm() > 0) {
            double hMetros = s.getAlturaCm() / 100.0;
            imc = Math.round((s.getPesoKg() / (hMetros * hMetros)) * 10.0) / 10.0;
        }
        return new SinalHistoricoResponse(
                s.getId(), s.getPaciente().getId(),
                s.getFrequenciaCardiaca(), s.getSaturacaoO2(), s.getTemperaturaC(),
                s.getPressaoSistolica(), s.getPressaoDiastolica(), s.getPesoKg(), s.getAlturaCm(),
                imc, s.getMedidoEm(), s.getRegistradoPor());
    }
}
