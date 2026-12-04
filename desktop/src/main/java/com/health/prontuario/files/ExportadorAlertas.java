package com.health.prontuario.files;

import com.health.prontuario.client.AlertaDto;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

/**
 * Exporta alertas para CSV (UTF-8 com marca BOM, para o Excel abrir os acentos corretamente).
 * Colunas: id;paciente_id;paciente;regra;severidade;justificativa;criado_em (instante ISO-8601 em UTC)
 */
public final class ExportadorAlertas {

    public static final String CABECALHO =
            "id;paciente_id;paciente;regra;severidade;justificativa;criado_em";

    private ExportadorAlertas() { }

    /** @return quantidade de alertas gravados */
    public static int exportar(List<AlertaDto> alertas, File destino) throws ArquivoInvalidoException {
        if (destino == null) {
            throw new ArquivoInvalidoException("Escolha onde salvar o arquivo.");
        }
        File pasta = destino.getAbsoluteFile().getParentFile();
        if (pasta == null || !pasta.isDirectory()) {
            throw new ArquivoInvalidoException("A pasta de destino não existe.");
        }
        if (destino.exists() && !destino.isFile()) {
            throw new ArquivoInvalidoException("O destino escolhido não é um arquivo.");
        }
        boolean podeGravar = destino.exists() ? destino.canWrite() : pasta.canWrite();
        if (!podeGravar) {
            throw new ArquivoInvalidoException("Sem permissão para gravar em " + pasta.getPath() + ".");
        }
        try (BufferedWriter w = Files.newBufferedWriter(destino.toPath(), StandardCharsets.UTF_8)) {
            w.write('﻿');
            w.write(CABECALHO);
            w.write("\r\n");
            for (AlertaDto a : alertas) {
                w.write(Csv.juntar(String.valueOf(a.id()), String.valueOf(a.pacienteId()), a.pacienteNome(),
                        a.regra(), a.severidade(), a.justificativa(),
                        a.criadoEm() == null ? "" : a.criadoEm().toString()));
                w.write("\r\n");
            }
        } catch (IOException e) {
            throw new ArquivoInvalidoException("Não foi possível gravar o arquivo: " + e.getMessage());
        }
        return alertas.size();
    }
}
