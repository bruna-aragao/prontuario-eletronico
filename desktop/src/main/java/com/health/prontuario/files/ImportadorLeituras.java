package com.health.prontuario.files;

import com.health.prontuario.util.Validacao;
import java.io.File;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Importa leituras de sinais vitais de um CSV.
 * Colunas: paciente_id;frequencia_cardiaca;saturacao_o2;temperatura_c;medido_em
 *  - paciente_id: número do paciente já cadastrado
 *  - frequencia_cardiaca: bpm (20 a 250); saturacao_o2: % (50 a 100); temperatura_c: °C (30 a 45, aceita vírgula)
 *  - medido_em: instante ISO-8601 em UTC (ex.: 2026-12-01T08:00:00Z); opcional
 *  - campos de sinais podem ficar vazios, mas ao menos um precisa ser informado
 */
public final class ImportadorLeituras {

    public static final String CABECALHO =
            "paciente_id;frequencia_cardiaca;saturacao_o2;temperatura_c;medido_em";

    private ImportadorLeituras() { }

    public static ResultadoLeitura<LeituraCsv> ler(File arquivo) throws ArquivoInvalidoException {
        List<String> linhas = ArquivoTexto.lerLinhas(arquivo);
        ArquivoTexto.conferirCabecalho(linhas, CABECALHO);

        List<Linha<LeituraCsv>> validas = new ArrayList<>();
        List<LinhaRejeitada> rejeitadas = new ArrayList<>();
        Set<String> vistas = new HashSet<>();

        for (int i = 1; i < linhas.size(); i++) {
            String texto = linhas.get(i);
            int numero = i + 1;
            if (texto.isBlank()) {
                continue;
            }
            try {
                List<String> c = Csv.dividir(texto);
                if (c.size() != 5) {
                    throw new IllegalArgumentException("esperados 5 campos separados por \";\", mas há " + c.size());
                }
                long pacienteId = lerPacienteId(c.get(0));
                Integer fc = Validacao.inteiro("Frequência cardíaca", c.get(1), 20, 250, "bpm");
                Integer spo2 = Validacao.inteiro("Saturação de O₂", c.get(2), 50, 100, "%");
                Double temp = Validacao.decimal("Temperatura", c.get(3), 30.0, 45.0, "°C");
                if (fc == null && spo2 == null && temp == null) {
                    throw new IllegalArgumentException("nenhum sinal vital informado");
                }
                Instant medidoEm = lerInstante(c.get(4));
                if (!vistas.add(texto.trim())) {
                    throw new IllegalArgumentException("linha repetida no arquivo");
                }
                validas.add(new Linha<>(numero, texto, new LeituraCsv(pacienteId, fc, spo2, temp, medidoEm)));
            } catch (IllegalArgumentException e) {
                rejeitadas.add(new LinhaRejeitada(numero, texto, e.getMessage()));
            }
        }
        return new ResultadoLeitura<>(validas, rejeitadas);
    }

    private static long lerPacienteId(String texto) {
        try {
            long id = Long.parseLong(texto.trim());
            if (id <= 0) {
                throw new NumberFormatException();
            }
            return id;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("paciente_id deve ser um número positivo");
        }
    }

    private static Instant lerInstante(String texto) {
        if (texto.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(texto.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "medido_em inválido. Use o formato 2026-12-01T08:00:00Z (UTC) ou deixe vazio");
        }
    }
}
