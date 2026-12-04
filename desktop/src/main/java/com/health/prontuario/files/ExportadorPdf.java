package com.health.prontuario.files;

import com.health.prontuario.client.RegistroDto;
import com.health.prontuario.ui.Formatos;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * Gera documentos PDF 1.4 válidos em Java puro (receitas, comprovantes de exame/atendimento ou resumo clínico)
 * com codificação WinAnsiEncoding para acentuação em português.
 */
public final class ExportadorPdf {

    private ExportadorPdf() { }

    /** Exporta um único registro ou resumo do histórico clínico em formato PDF. */
    public static int exportar(String nomePaciente, List<RegistroDto> registros,
                               boolean incluirNotas, File destino) throws ArquivoInvalidoException {
        ExportadorHistorico.validarDestino(destino);
        List<RegistroDto> lista = registros == null ? List.of() : registros;
        List<String> linhas = montarLinhas(nomePaciente, lista, incluirNotas);
        byte[] pdf = gerarPdfBytes(linhas);
        try {
            Files.write(destino.toPath(), pdf);
        } catch (IOException e) {
            throw new ArquivoInvalidoException("Não foi possível gravar o PDF \"" + destino.getName() + "\".");
        }
        return lista.size();
    }

    private static List<String> montarLinhas(String nomePaciente, List<RegistroDto> lista, boolean incluirNotas) {
        List<String> linhas = new ArrayList<>();
        linhas.add("B|PRONTUARIO ELETRONICO - DOCUMENTO CLINICO");
        linhas.add("N|Paciente: " + (nomePaciente == null || nomePaciente.isBlank() ? "Não informado" : nomePaciente));
        linhas.add("N|Total de registros incluidos: " + lista.size());
        linhas.add("S|--------------------------------------------------------------------------------");
        if (lista.isEmpty()) {
            linhas.add("N|Nenhum registro encontrado para exportacao.");
            return linhas;
        }
        int max = Math.min(lista.size(), 18);
        for (int i = 0; i < max; i++) {
            RegistroDto r = lista.get(i);
            String cab = String.format("[%s] %s - %s", r.tipo(), Formatos.dataHora(r.criadoEm()), r.titulo());
            linhas.add("B|" + cab);
            String det = "Detalhe/Posologia: " + r.detalhe()
                    + (r.unidade() != null && !r.unidade().isBlank() ? " (" + r.unidade() + ")" : "");
            linhas.addAll(quebrarLinha("N|" + det, 84));
            linhas.add("N|Profissional responsavel: " + r.responsavel()
                    + (r.anexoNome() != null ? "  |  Anexo: " + r.anexoNome() : ""));
            if (incluirNotas && r.nota() != null && !r.nota().isBlank()) {
                linhas.addAll(quebrarLinha("N|Nota clinica: " + r.nota(), 84));
            }
            linhas.add("N| ");
        }
        return linhas;
    }

    private static List<String> quebrarLinha(String prefixada, int limite) {
        String prefixo = prefixada.substring(0, 2);
        String texto = prefixada.substring(2);
        List<String> out = new ArrayList<>();
        while (texto.length() > limite) {
            int corte = texto.lastIndexOf(' ', limite);
            if (corte <= 15) corte = limite;
            out.add(prefixo + texto.substring(0, corte));
            texto = "  " + texto.substring(corte).trim();
        }
        out.add(prefixo + texto);
        return out;
    }

    static byte[] gerarPdfBytes(List<String> linhas) {
        StringBuilder stream = new StringBuilder();
        stream.append("BT\n");
        int y = 795;
        for (String item : linhas) {
            if (y < 48) break;
            boolean negrito = item.startsWith("B|");
            String texto = item.substring(2);
            stream.append(negrito ? "/F2 11 Tf\n" : "/F1 10 Tf\n");
            stream.append("1 0 0 1 45 ").append(y).append(" Tm (")
                    .append(escaparPdf(texto)).append(") Tj\n");
            y -= negrito ? 16 : 14;
        }
        stream.append("ET\n");
        byte[] conteudo = stream.toString().getBytes(StandardCharsets.ISO_8859_1);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();
        escreverAscii(out, "%PDF-1.4\n");

        offsets.add(out.size());
        escreverAscii(out, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

        offsets.add(out.size());
        escreverAscii(out, "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n");

        offsets.add(out.size());
        escreverAscii(out, "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] "
                + "/Resources << /Font << /F1 4 0 R /F2 5 0 R >> >> /Contents 6 0 R >>\nendobj\n");

        offsets.add(out.size());
        escreverAscii(out, "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>\nendobj\n");

        offsets.add(out.size());
        escreverAscii(out, "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>\nendobj\n");

        offsets.add(out.size());
        escreverAscii(out, "6 0 obj\n<< /Length " + conteudo.length + " >>\nstream\n");
        out.writeBytes(conteudo);
        escreverAscii(out, "endstream\nendobj\n");

        int xrefOffset = out.size();
        escreverAscii(out, "xref\n0 " + (offsets.size() + 1) + "\n");
        escreverAscii(out, "0000000000 65535 f \n");
        for (int off : offsets) {
            escreverAscii(out, String.format("%010d 00000 n \n", off));
        }
        escreverAscii(out, "trailer\n<< /Size " + (offsets.size() + 1) + " /Root 1 0 R >>\n");
        escreverAscii(out, "startxref\n" + xrefOffset + "\n%%EOF\n");
        return out.toByteArray();
    }

    private static void escreverAscii(ByteArrayOutputStream out, String s) {
        out.writeBytes(s.getBytes(StandardCharsets.ISO_8859_1));
    }

    private static String escaparPdf(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '\\' || ch == '(' || ch == ')') {
                sb.append('\\').append(ch);
            } else if (ch >= 32 && ch <= 255) {
                sb.append(ch);
            } else {
                sb.append(' ');
            }
        }
        return sb.toString();
    }
}
