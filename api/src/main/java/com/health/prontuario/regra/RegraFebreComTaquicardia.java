package com.health.prontuario.regra;

import com.health.prontuario.model.Severidade;
import com.health.prontuario.model.SinalVital;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Regra 2 (combinada): temperatura >= 38,0 °C junto de FC > 100 bpm -> ALTA. Valores didáticos. */
@Component
public class RegraFebreComTaquicardia implements RegraAlerta {

    static final double TEMP_MIN = 38.0;
    static final int FC_MIN = 100;

    @Override
    public String nome() { return "FEBRE_COM_TAQUICARDIA"; }

    @Override
    public Optional<ResultadoAlerta> avaliar(SinalVital s) {
        Double t = s.getTemperaturaC();
        Integer fc = s.getFrequenciaCardiaca();
        if (t == null || fc == null || t < TEMP_MIN || fc <= FC_MIN) {
            return Optional.empty();
        }
        return Optional.of(new ResultadoAlerta(Severidade.ALTA,
                "Temperatura " + t + " °C combinada com frequência cardíaca " + fc + " bpm"));
    }
}
