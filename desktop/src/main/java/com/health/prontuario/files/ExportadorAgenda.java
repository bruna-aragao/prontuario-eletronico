package com.health.prontuario.files;

import com.health.prontuario.client.AgendamentoDto;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

/** Exporta a agenda de consultas e exames para CSV (UTF-8 com BOM). */
public final class ExportadorAgenda {

    public static final String CABECALHO = "id;paciente_id;paciente;tipo;descricao;data_hora";

    private ExportadorAgenda() { }

    public static int exportar(List<AgendamentoDto> lista, File destino) throws ArquivoInvalidoException {
        ExportadorHistorico.validarDestino(destino);
        try (BufferedWriter w = Files.newBufferedWriter(destino.toPath(), StandardCharsets.UTF_8)) {
            w.write('\uFEFF');
            w.write(CABECALHO);
            w.write("\r\n");
            for (AgendamentoDto a : lista) {
                w.write(Csv.juntar(
                        String.valueOf(a.id()),
                        String.valueOf(a.pacienteId()),
                        a.pacienteNome(),
                        a.tipo(),
                        a.descricao(),
                        a.dataHora() == null ? "" : a.dataHora().toString()));
                w.write("\r\n");
            }
        } catch (IOException e) {
            throw new ArquivoInvalidoException("Não foi possível gravar o arquivo: " + e.getMessage());
        }
        return lista.size();
    }
}
