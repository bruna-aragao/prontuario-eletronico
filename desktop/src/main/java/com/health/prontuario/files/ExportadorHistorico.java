package com.health.prontuario.files;

import com.health.prontuario.client.RegistroDto;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

/** Exporta o histórico clínico do paciente para CSV (UTF-8 com BOM para abrir no Excel). */
public final class ExportadorHistorico {

    public static final String CABECALHO_MEDICO = "data;tipo;titulo;detalhe;unidade;responsavel;anexo;nota_clinica";
    public static final String CABECALHO_PACIENTE = "data;tipo;titulo;detalhe;unidade;responsavel;anexo";

    private ExportadorHistorico() { }

    public static int exportar(List<RegistroDto> registros, boolean incluirNotas, File destino)
            throws ArquivoInvalidoException {
        validarDestino(destino);
        try (BufferedWriter w = Files.newBufferedWriter(destino.toPath(), StandardCharsets.UTF_8)) {
            w.write('\uFEFF');
            w.write(incluirNotas ? CABECALHO_MEDICO : CABECALHO_PACIENTE);
            w.write("\r\n");
            for (RegistroDto r : registros) {
                if (incluirNotas) {
                    w.write(Csv.juntar(
                            r.criadoEm() == null ? "" : r.criadoEm().toString(),
                            r.tipo(), r.titulo(), r.detalhe(), r.unidade(),
                            r.responsavel(), r.anexoNome(), r.nota()));
                } else {
                    w.write(Csv.juntar(
                            r.criadoEm() == null ? "" : r.criadoEm().toString(),
                            r.tipo(), r.titulo(), r.detalhe(), r.unidade(),
                            r.responsavel(), r.anexoNome()));
                }
                w.write("\r\n");
            }
        } catch (IOException e) {
            throw new ArquivoInvalidoException("Não foi possível gravar o arquivo: " + e.getMessage());
        }
        return registros.size();
    }

    static void validarDestino(File destino) throws ArquivoInvalidoException {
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
    }
}
