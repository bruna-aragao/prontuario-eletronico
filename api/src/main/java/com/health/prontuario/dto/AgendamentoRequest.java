package com.health.prontuario.dto;

import com.health.prontuario.model.TipoAgendamento;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record AgendamentoRequest(
        @NotNull(message = "informe o paciente") Long pacienteId,
        @NotNull(message = "informe o tipo (CONSULTA ou EXAME)") TipoAgendamento tipo,
        @NotBlank(message = "informe a especialidade ou o nome do exame")
        @Size(max = 100, message = "no máximo 100 caracteres") String descricao,
        @NotNull(message = "informe a data e a hora") LocalDateTime dataHora,
        String medicoLogin,
        String especialidade) {

    public AgendamentoRequest(Long pacienteId, TipoAgendamento tipo, String descricao, LocalDateTime dataHora) {
        this(pacienteId, tipo, descricao, dataHora, null, null);
    }
}
