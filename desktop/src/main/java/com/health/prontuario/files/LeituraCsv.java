package com.health.prontuario.files;

import java.time.Instant;

/** Leitura de sinais vitais vinda do CSV (5 colunas básicas ou 9 colunas com PA/IMC). */
public record LeituraCsv(long pacienteId, Integer frequencia, Integer saturacao,
                         Double temperatura, Instant medidoEm,
                         Integer pressaoSistolica, Integer pressaoDiastolica,
                         Double pesoKg, Double alturaCm) {

    public LeituraCsv(long pacienteId, Integer frequencia, Integer saturacao,
                      Double temperatura, Instant medidoEm) {
        this(pacienteId, frequencia, saturacao, temperatura, medidoEm, null, null, null, null);
    }
}
