package com.health.prontuario.integration;

import com.health.prontuario.dto.SinalRequest;
import java.time.Duration;
import java.time.Instant;
import java.util.Random;

/**
 * Adaptador simulado de um monitor de sinais vitais. Dados 100% fictícios.
 *
 * <p>Faixas sorteadas de forma uniforme (valores didáticos, de propósito além dos limites das regras,
 * para que parte das leituras gere alerta):
 * <ul>
 *   <li>frequência cardíaca: 60 a 139 bpm</li>
 *   <li>saturação de O2: 88 a 100 %</li>
 *   <li>temperatura: 35,5 a 40,4 °C, em passos de 0,1</li>
 * </ul>
 * Uma leitura a cada {@code intervalo}, a partir de {@code inicio}. Com o mesmo {@link Random}
 * (mesma semente e mesmo ponto da sequência) a sequência é sempre a mesma; é a mesma regra de
 * {@code dados/GeradorDados.java}.
 */
public class MonitorSimulado implements FonteLeituras {

    static final int FC_MIN = 60;
    static final int FC_FAIXA = 80;      // 60..139
    static final int SPO2_MIN = 88;
    static final int SPO2_FAIXA = 13;    // 88..100
    static final double TEMP_MIN = 35.5;
    static final int TEMP_PASSOS = 50;   // 35,5..40,4

    private final Random random;
    private final Instant inicio;
    private final Duration intervalo;
    private long geradas;

    public MonitorSimulado(Random random, Instant inicio, Duration intervalo) {
        if (random == null || inicio == null || intervalo == null) {
            throw new IllegalArgumentException("Gerador, início e intervalo são obrigatórios");
        }
        if (intervalo.isZero() || intervalo.isNegative()) {
            throw new IllegalArgumentException("O intervalo entre leituras deve ser positivo");
        }
        this.random = random;
        this.inicio = inicio;
        this.intervalo = intervalo;
    }

    @Override
    public String nome() {
        return "simulador";
    }

    @Override
    public SinalRequest proximaLeitura() {
        // A ordem dos sorteios (FC, SpO2, temperatura) não pode mudar: é ela que mantém os dados
        // iguais aos de dados/leituras.csv.
        int fc = FC_MIN + random.nextInt(FC_FAIXA);
        int spo2 = SPO2_MIN + random.nextInt(SPO2_FAIXA);
        double temp = TEMP_MIN + random.nextInt(TEMP_PASSOS) / 10.0;
        Instant medidoEm = inicio.plus(intervalo.multipliedBy(geradas));
        geradas++;
        return new SinalRequest(fc, spo2, temp, medidoEm);
    }

    @Override
    public String toString() {
        return "MonitorSimulado{inicio=" + inicio + ", intervalo=" + intervalo + ", geradas=" + geradas + "}";
    }
}
