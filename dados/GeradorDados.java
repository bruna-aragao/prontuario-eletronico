import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Random;

/**
 * Gera os CSVs de dados 100% fictícios, sempre iguais (semente fixa 42).
 * Mesma lógica do perfil dev da API (DadosIniciais): 20 pacientes e 100 leituras.
 *
 * Uso (Java 17+), a partir da pasta dados/:   java GeradorDados.java
 */
public class GeradorDados {

    static final long SEMENTE = 42L;
    static final Instant INICIO = Instant.parse("2026-12-01T08:00:00Z");

    public static void main(String[] args) throws IOException {
        Random rnd = new Random(SEMENTE);

        try (PrintWriter w = new PrintWriter(Path.of("pacientes.csv").toFile(), StandardCharsets.UTF_8)) {
            w.print("nome;data_nascimento;usuario\r\n");
            for (int i = 1; i <= 20; i++) {
                LocalDate nasc = LocalDate.of(1950 + rnd.nextInt(55), 1 + rnd.nextInt(12), 1 + rnd.nextInt(28));
                w.print(String.format("Paciente Fictício %02d;%s;\r\n", i, nasc));
            }
        }

        try (PrintWriter w = new PrintWriter(Path.of("leituras.csv").toFile(), StandardCharsets.UTF_8)) {
            w.print("paciente_id;frequencia_cardiaca;saturacao_o2;temperatura_c;medido_em\r\n");
            for (int i = 0; i < 100; i++) {
                int paciente = i % 20 + 1;
                int fc = 60 + rnd.nextInt(80);
                int spo2 = 88 + rnd.nextInt(13);
                double temp = 35.5 + rnd.nextInt(50) / 10.0;
                w.print(String.format(Locale.ROOT, "%d;%d;%d;%.1f;%s\r\n",
                        paciente, fc, spo2, temp, INICIO.plus(i * 10L, ChronoUnit.MINUTES)));
            }
        }
        System.out.println("Gerados pacientes.csv (20 linhas) e leituras.csv (100 linhas).");
    }
}
