package com.health.prontuario.model;

/** Classificação de risco baseada no Protocolo de Manchester. */
public enum PrioridadeManchester {
    VERMELHO(1, "Emergência — Atendimento Imediato"),
    LARANJA(2, "Muito Urgente — Até 10 min"),
    AMARELO(3, "Urgente — Até 60 min"),
    VERDE(4, "Pouco Urgente — Até 120 min"),
    AZUL(5, "Não Urgente — Até 240 min");

    private final int ordem;
    private final String rotulo;

    PrioridadeManchester(int ordem, String rotulo) {
        this.ordem = ordem;
        this.rotulo = rotulo;
    }

    public int getOrdem() {
        return ordem;
    }

    public String getRotulo() {
        return rotulo;
    }
}
