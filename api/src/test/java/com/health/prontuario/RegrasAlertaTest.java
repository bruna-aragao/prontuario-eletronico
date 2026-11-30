package com.health.prontuario;

import static org.junit.jupiter.api.Assertions.*;

import com.health.prontuario.model.Severidade;
import com.health.prontuario.model.SinalVital;
import com.health.prontuario.regra.RegraFebreComTaquicardia;
import com.health.prontuario.regra.RegraLimitesVitais;
import com.health.prontuario.regra.ResultadoAlerta;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class RegrasAlertaTest {

    private final RegraLimitesVitais limites = new RegraLimitesVitais();
    private final RegraFebreComTaquicardia febre = new RegraFebreComTaquicardia();

    private SinalVital sinal(Integer fc, Integer spo2, Double temp) {
        return new SinalVital(null, fc, spo2, temp, Instant.now(), "teste");
    }

    @Test
    void casoNormalNaoGeraAlerta() {
        assertTrue(limites.avaliar(sinal(80, 98, 36.5)).isEmpty());
        assertTrue(febre.avaliar(sinal(80, 98, 36.5)).isEmpty());
    }

    @Test
    void valoresNoLimiteExatoNaoDisparamFrequencia() {
        assertTrue(limites.avaliar(sinal(120, null, null)).isEmpty());
        assertTrue(limites.avaliar(sinal(121, null, null)).isPresent());
        assertTrue(limites.avaliar(sinal(null, 92, null)).isEmpty());
        assertEquals(Severidade.MEDIA, limites.avaliar(sinal(null, 91, null)).orElseThrow().severidade());
    }

    @Test
    void saturacaoMuitoBaixaEhAltaComJustificativa() {
        ResultadoAlerta r = limites.avaliar(sinal(null, 85, null)).orElseThrow();
        assertEquals(Severidade.ALTA, r.severidade());
        assertTrue(r.justificativa().contains("85"));
    }

    @Test
    void febreComTaquicardiaEhAlta() {
        Optional<ResultadoAlerta> r = febre.avaliar(sinal(110, 97, 38.6));
        assertEquals(Severidade.ALTA, r.orElseThrow().severidade());
        assertTrue(febre.avaliar(sinal(100, 97, 38.6)).isEmpty());
    }

    @Test
    void ausenciaDeSinaisNaoQuebraARegra() {
        assertTrue(limites.avaliar(sinal(null, null, null)).isEmpty());
        assertTrue(febre.avaliar(sinal(null, null, null)).isEmpty());
    }
}
