package com.health.prontuario.regra;

import com.health.prontuario.model.Severidade;
import com.health.prontuario.model.SinalVital;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Regra 1 (limites isolados). Valores didáticos, NÃO clínicos:
 *  FC (bpm):  > 120 ou < 50 -> MEDIA
 *  SpO2 (%):  < 92 -> MEDIA; < 90 -> ALTA
 *  Temp (°C): >= 38,0 -> MEDIA; >= 39,5 -> ALTA
 */
@Component
public class RegraLimitesVitais implements RegraAlerta {

    static final int FC_MAX = 120;
    static final int FC_MIN = 50;
    static final int SPO2_MEDIA = 92;
    static final int SPO2_ALTA = 90;
    static final double TEMP_MEDIA = 38.0;
    static final double TEMP_ALTA = 39.5;

    @Override
    public String nome() { return "LIMITES_VITAIS"; }

    @Override
    public Optional<ResultadoAlerta> avaliar(SinalVital s) {
        Severidade maior = null;
        List<String> motivos = new ArrayList<>();

        Integer fc = s.getFrequenciaCardiaca();
        if (fc != null && fc > FC_MAX) {
            motivos.add("Frequência cardíaca " + fc + " bpm acima de " + FC_MAX + " bpm");
            maior = maximo(maior, Severidade.MEDIA);
        } else if (fc != null && fc < FC_MIN) {
            motivos.add("Frequência cardíaca " + fc + " bpm abaixo de " + FC_MIN + " bpm");
            maior = maximo(maior, Severidade.MEDIA);
        }

        Integer spo2 = s.getSaturacaoO2();
        if (spo2 != null && spo2 < SPO2_ALTA) {
            motivos.add("Saturação " + spo2 + "% abaixo de " + SPO2_ALTA + "%");
            maior = maximo(maior, Severidade.ALTA);
        } else if (spo2 != null && spo2 < SPO2_MEDIA) {
            motivos.add("Saturação " + spo2 + "% abaixo de " + SPO2_MEDIA + "%");
            maior = maximo(maior, Severidade.MEDIA);
        }

        Double t = s.getTemperaturaC();
        if (t != null && t >= TEMP_ALTA) {
            motivos.add("Temperatura " + t + " °C a partir de " + TEMP_ALTA + " °C");
            maior = maximo(maior, Severidade.ALTA);
        } else if (t != null && t >= TEMP_MEDIA) {
            motivos.add("Temperatura " + t + " °C a partir de " + TEMP_MEDIA + " °C");
            maior = maximo(maior, Severidade.MEDIA);
        }

        if (maior == null) {
            return Optional.empty();
        }
        return Optional.of(new ResultadoAlerta(maior, String.join("; ", motivos)));
    }

    private static Severidade maximo(Severidade a, Severidade b) {
        return (a == null || b.ordinal() > a.ordinal()) ? b : a;
    }
}
