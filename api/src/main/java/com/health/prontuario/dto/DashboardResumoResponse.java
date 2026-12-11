package com.health.prontuario.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * DTO consolidado retornado por GET /dashboard/resumo para alimentar a Tela Inicial (+saúde)
 * de Recepção, Médicos e Administração em uma única chamada.
 */
public record DashboardResumoResponse(
        long consultasHoje,
        long concluidasHoje,
        long canceladasTotal,
        long pacientesNaFila,
        long totalPacientes,
        long alertasAtivos,
        List<AgendamentoResponse> consultasDoDia,
        List<AgendamentoResponse> proximosSeteDias,
        List<TriagemResponse> filaEspera,
        Map<String, Long> manchesterPorPrioridade,
        List<SerieDiaItem> agendaSemanal,
        List<AlertaResumoItem> alertasRecentes,
        List<AniversarianteItem> aniversariantesMes) {

    /** Ponto de dados diário utilizado no gráfico de barras semanal da Tela Inicial. */
    public record SerieDiaItem(String dataIso, String rotuloDia, long total, long concluidas) { }

    /** Resumo de alerta clínico recente exibido para médicos e administradores. */
    public record AlertaResumoItem(
            Long id,
            Long pacienteId,
            String pacienteNome,
            String regra,
            String severidade,
            String justificativa,
            Instant criadoEm) { }

    /** Paciente aniversariante do mês atual para ações de acolhimento da recepção. */
    public record AniversarianteItem(Long id, String nome, int dia, int idade) { }
}
