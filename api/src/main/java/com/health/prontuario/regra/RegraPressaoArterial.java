package com.health.prontuario.regra;

import com.health.prontuario.model.Severidade;
import com.health.prontuario.model.SinalVital;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Regra 3 (Pressão Arterial):
 *  PA Sistólica >= 180 ou Diastólica >= 120 mmHg -> ALTA
 *  PA Sistólica >= 140 ou Diastólica >= 90 mmHg  -> MEDIA
 *  PA Sistólica < 90 ou Diastólica < 60 mmHg    -> MEDIA
 */
@Component
public class RegraPressaoArterial implements RegraAlerta {

    @Override
    public String nome() {
        return "PRESSAO_ARTERIAL";
    }

    @Override
    public Optional<ResultadoAlerta> avaliar(SinalVital s) {
        Integer sis = s.getPressaoSistolica();
        Integer dia = s.getPressaoDiastolica();
        if (sis == null && dia == null) {
            return Optional.empty();
        }
        Severidade maior = null;
        List<String> motivos = new ArrayList<>();

        if (sis != null) {
            if (sis >= 180) {
                motivos.add("Pressão sistólica " + sis + " mmHg (>= 180 mmHg)");
                maior = Severidade.ALTA;
            } else if (sis >= 140) {
                motivos.add("Pressão sistólica " + sis + " mmHg (>= 140 mmHg)");
                maior = Severidade.MEDIA;
            } else if (sis < 90) {
                motivos.add("Pressão sistólica " + sis + " mmHg (< 90 mmHg)");
                maior = Severidade.MEDIA;
            }
        }
        if (dia != null) {
            if (dia >= 120) {
                motivos.add("Pressão diastólica " + dia + " mmHg (>= 120 mmHg)");
                maior = Severidade.ALTA;
            } else if (dia >= 90) {
                motivos.add("Pressão diastólica " + dia + " mmHg (>= 90 mmHg)");
                if (maior == null) maior = Severidade.MEDIA;
            } else if (dia < 60) {
                motivos.add("Pressão diastólica " + dia + " mmHg (< 60 mmHg)");
                if (maior == null) maior = Severidade.MEDIA;
            }
        }
        if (maior == null) {
            return Optional.empty();
        }
        return Optional.of(new ResultadoAlerta(maior, String.join("; ", motivos)));
    }
}
