package com.health.prontuario.dto;

import com.health.prontuario.model.TipoRegistro;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Campos por tipo:
 *  EXAME       -> titulo = nome do exame, detalhe = resultado, unidade obrigatória
 *  RECEITA     -> titulo = medicamento,   detalhe = posologia
 *  ATENDIMENTO -> titulo = motivo,        detalhe = resumo
 */
public record RegistroRequest(
        @NotNull TipoRegistro tipo,
        @NotBlank String titulo,
        @NotBlank String detalhe,
        String unidade,
        String nota) { }
