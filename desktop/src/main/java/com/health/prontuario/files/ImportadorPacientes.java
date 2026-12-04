package com.health.prontuario.files;

import com.health.prontuario.util.Validacao;
import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Importa pacientes de um CSV.
 * Colunas: nome;data_nascimento;usuario
 *  - data_nascimento: dd/mm/aaaa ou aaaa-mm-dd; não pode ser futura
 *  - usuario: opcional (login do paciente)
 * Linhas em branco são ignoradas. Linha inválida ou repetida é rejeitada com o motivo.
 */
public final class ImportadorPacientes {

    public static final String CABECALHO = "nome;data_nascimento;usuario";

    private ImportadorPacientes() { }

    public static ResultadoLeitura<PacienteCsv> ler(File arquivo, LocalDate hoje) throws ArquivoInvalidoException {
        List<String> linhas = ArquivoTexto.lerLinhas(arquivo);
        ArquivoTexto.conferirCabecalho(linhas, CABECALHO);

        List<Linha<PacienteCsv>> validas = new ArrayList<>();
        List<LinhaRejeitada> rejeitadas = new ArrayList<>();
        Set<String> vistos = new HashSet<>();

        for (int i = 1; i < linhas.size(); i++) {
            String texto = linhas.get(i);
            int numero = i + 1;
            if (texto.isBlank()) {
                continue;
            }
            try {
                List<String> c = Csv.dividir(texto);
                if (c.size() != 3) {
                    throw new IllegalArgumentException("esperados 3 campos separados por \";\", mas há " + c.size());
                }
                String nome = Validacao.obrigatorio("Nome", c.get(0));
                LocalDate nascimento = lerData(c.get(1), hoje);
                String usuario = c.get(2).trim().isEmpty() ? null : c.get(2).trim();
                if (!vistos.add(nome.toLowerCase(Locale.ROOT) + "|" + nascimento)) {
                    throw new IllegalArgumentException("paciente repetido no arquivo (mesmo nome e data de nascimento)");
                }
                validas.add(new Linha<>(numero, texto, new PacienteCsv(nome, nascimento, usuario)));
            } catch (IllegalArgumentException e) {
                rejeitadas.add(new LinhaRejeitada(numero, texto, e.getMessage()));
            }
        }
        return new ResultadoLeitura<>(validas, rejeitadas);
    }

    private static LocalDate lerData(String texto, LocalDate hoje) {
        String t = texto.trim();
        if (t.matches("\\d{4}-\\d{2}-\\d{2}")) {
            try {
                LocalDate d = LocalDate.parse(t);
                if (d.isAfter(hoje)) {
                    throw new IllegalArgumentException("Data de nascimento não pode estar no futuro.");
                }
                return d;
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException("Data de nascimento inválida: " + t);
            }
        }
        return Validacao.dataNascimento(t, hoje);
    }
}
