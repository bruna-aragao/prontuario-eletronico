package com.health.prontuario.files;

import java.util.List;

/** O que foi lido de um CSV: linhas aproveitáveis e linhas rejeitadas (nunca some linha em silêncio). */
public record ResultadoLeitura<T>(List<Linha<T>> validas, List<LinhaRejeitada> rejeitadas) {

    public int totalLido() {
        return validas.size() + rejeitadas.size();
    }
}
