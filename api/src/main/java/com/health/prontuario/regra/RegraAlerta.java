package com.health.prontuario.regra;

import com.health.prontuario.model.SinalVital;
import java.util.Optional;

/** Contrato das regras de triagem simulada. Cada regra devolve um alerta ou nada. */
public interface RegraAlerta {

    String nome();

    Optional<ResultadoAlerta> avaliar(SinalVital sinal);
}
