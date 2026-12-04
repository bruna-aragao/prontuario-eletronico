package com.health.prontuario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.health.prontuario.dto.SinalRequest;
import com.health.prontuario.integration.FonteLeituras;
import com.health.prontuario.integration.MonitorSimulado;
import java.time.Duration;
import java.time.Instant;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Fonte de leituras simulada (pacote integration): cenários normal, limite e falha. */
class MonitorSimuladoTest {

    private static final Instant INICIO = Instant.parse("2026-12-01T08:00:00Z");
    private static final Duration DEZ_MIN = Duration.ofMinutes(10);

    /** Igual ao perfil dev e a dados/GeradorDados.java: semente 42, depois das 20 datas de nascimento. */
    private static FonteLeituras comoNosDadosDoProjeto() {
        Random r = new Random(42);
        for (int i = 0; i < 20; i++) {
            r.nextInt(55);
            r.nextInt(12);
            r.nextInt(28);
        }
        return new MonitorSimulado(r, INICIO, DEZ_MIN);
    }

    @Test
    void normalReproduzAsPrimeirasLinhasDeLeiturasCsv() {
        FonteLeituras m = comoNosDadosDoProjeto();
        assertEquals(new SinalRequest(117, 97, 35.7, INICIO), m.proximaLeitura());
        assertEquals(new SinalRequest(101, 99, 39.9, INICIO.plus(DEZ_MIN)), m.proximaLeitura());
        assertEquals(new SinalRequest(138, 90, 38.0, INICIO.plus(DEZ_MIN.multipliedBy(2))), m.proximaLeitura());
        assertEquals("simulador", m.nome());
    }

    @Test
    void normalMesmaSementeGeraSempreAMesmaSequencia() {
        FonteLeituras a = new MonitorSimulado(new Random(7), INICIO, DEZ_MIN);
        FonteLeituras b = new MonitorSimulado(new Random(7), INICIO, DEZ_MIN);
        for (int i = 0; i < 100; i++) {
            assertEquals(a.proximaLeitura(), b.proximaLeitura());
        }
    }

    @Test
    void limiteValoresFicamExatamenteNasFaixasDocumentadas() {
        FonteLeituras m = new MonitorSimulado(new Random(42), INICIO, DEZ_MIN);
        int fcMin = Integer.MAX_VALUE, fcMax = Integer.MIN_VALUE, spMin = Integer.MAX_VALUE, spMax = Integer.MIN_VALUE;
        double tMin = Double.MAX_VALUE, tMax = -Double.MAX_VALUE;
        for (int i = 0; i < 20_000; i++) {
            SinalRequest s = m.proximaLeitura();
            fcMin = Math.min(fcMin, s.frequenciaCardiaca());
            fcMax = Math.max(fcMax, s.frequenciaCardiaca());
            spMin = Math.min(spMin, s.saturacaoO2());
            spMax = Math.max(spMax, s.saturacaoO2());
            tMin = Math.min(tMin, s.temperaturaC());
            tMax = Math.max(tMax, s.temperaturaC());
        }
        // Com 20 mil sorteios as pontas aparecem: confere que nada passa delas.
        assertEquals(60, fcMin);
        assertEquals(139, fcMax);
        assertEquals(88, spMin);
        assertEquals(100, spMax);
        assertEquals(35.5, tMin, 1e-9);
        assertEquals(40.4, tMax, 1e-9);
    }

    @Test
    void limiteCadaLeituraFicaUmIntervaloDepoisDaAnterior() {
        FonteLeituras m = new MonitorSimulado(new Random(1), INICIO, Duration.ofMinutes(5));
        Instant anterior = m.proximaLeitura().medidoEm();
        assertEquals(INICIO, anterior);
        for (int i = 0; i < 50; i++) {
            Instant atual = m.proximaLeitura().medidoEm();
            assertEquals(Duration.ofMinutes(5), Duration.between(anterior, atual));
            anterior = atual;
        }
        assertTrue(m.toString().contains("geradas=51"));
    }

    @Test
    void falhaParametrosInvalidosSaoRecusados() {
        assertThrows(IllegalArgumentException.class, () -> new MonitorSimulado(null, INICIO, DEZ_MIN));
        assertThrows(IllegalArgumentException.class, () -> new MonitorSimulado(new Random(), null, DEZ_MIN));
        assertThrows(IllegalArgumentException.class, () -> new MonitorSimulado(new Random(), INICIO, null));
        assertThrows(IllegalArgumentException.class, () -> new MonitorSimulado(new Random(), INICIO, Duration.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> new MonitorSimulado(new Random(), INICIO, Duration.ofMinutes(-1)));
    }
}
