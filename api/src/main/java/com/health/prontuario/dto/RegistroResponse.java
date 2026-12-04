package com.health.prontuario.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.health.prontuario.model.RegistroClinico;
import com.health.prontuario.model.TipoRegistro;
import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record RegistroResponse(Long id, TipoRegistro tipo, String titulo, String detalhe,
                               String unidade, String responsavel, Instant criadoEm, String nota,
                               String anexoNome, Long anexoTamanho) {

    public static RegistroResponse de(RegistroClinico r, String notaDecifrada) {
        return new RegistroResponse(r.getId(), r.getTipo(), r.getTitulo(), r.getDetalhe(),
                r.getUnidade(), r.getResponsavel(), r.getCriadoEm(), notaDecifrada,
                r.getAnexoNome(), r.getAnexoTamanho());
    }
}
