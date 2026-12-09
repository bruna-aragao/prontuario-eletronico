package com.health.prontuario.dto;

import com.health.prontuario.model.Triagem;
import java.time.Instant;
import java.util.List;

/** Dados públicos enxutos para o painel TV da recepção, sem expor sintomas ou notas clínicas sensíveis. */
public record PainelChamadaResponse(
        PainelItem ultimaChamada,
        List<PainelItem> chamadasRecentes,
        List<PainelItem> filaEspera) {

    public record PainelItem(
            Long id,
            String nomeExibicao,
            String prioridade,
            String status,
            String medicoNome,
            String salaConsultorio,
            Instant chamadoEm,
            int quantidadeChamadas) {

        public static PainelItem de(Triagem t, String medicoNome) {
            String nome = (t.getPaciente().getNomeSocial() != null && !t.getPaciente().getNomeSocial().isBlank())
                    ? t.getPaciente().getNomeSocial()
                    : t.getPaciente().getNome();
            return new PainelItem(
                    t.getId(),
                    nome,
                    t.getPrioridade().name(),
                    t.getStatus().name(),
                    medicoNome,
                    t.getSalaConsultorio(),
                    t.getChamadoEm(),
                    t.getQuantidadeChamadas());
        }
    }
}
