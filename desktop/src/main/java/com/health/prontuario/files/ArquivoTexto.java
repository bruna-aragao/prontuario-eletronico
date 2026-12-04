package com.health.prontuario.files;

import java.io.File;
import java.io.IOException;
import java.nio.charset.MalformedInputException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Locale;

/** Verificações com java.io.File e leitura de arquivos de texto (CSV em UTF-8). */
public final class ArquivoTexto {

    public static final long TAMANHO_MAXIMO = 5L * 1024 * 1024;

    private ArquivoTexto() { }

    /** Confere o arquivo (existe, é arquivo, legível, .csv, não vazio, tamanho) e devolve as linhas. */
    public static List<String> lerLinhas(File arquivo) throws ArquivoInvalidoException {
        if (arquivo == null || !arquivo.exists()) {
            throw new ArquivoInvalidoException("Arquivo não encontrado.");
        }
        if (!arquivo.isFile()) {
            throw new ArquivoInvalidoException("O caminho escolhido não é um arquivo.");
        }
        if (!arquivo.canRead()) {
            throw new ArquivoInvalidoException("Sem permissão para ler o arquivo " + arquivo.getName() + ".");
        }
        if (!arquivo.getName().toLowerCase(Locale.ROOT).endsWith(".csv")) {
            throw new ArquivoInvalidoException("Escolha um arquivo com extensão .csv.");
        }
        if (arquivo.length() == 0) {
            throw new ArquivoInvalidoException("O arquivo está vazio.");
        }
        if (arquivo.length() > TAMANHO_MAXIMO) {
            throw new ArquivoInvalidoException("Arquivo grande demais (máximo de 5 MB).");
        }
        List<String> linhas;
        try {
            linhas = Files.readAllLines(arquivo.toPath(), StandardCharsets.UTF_8);
        } catch (MalformedInputException e) {
            throw new ArquivoInvalidoException(
                    "O arquivo não está em UTF-8. No Excel, salve como \"CSV UTF-8 (delimitado por vírgulas)\".");
        } catch (IOException e) {
            throw new ArquivoInvalidoException("Não foi possível ler o arquivo: " + e.getMessage());
        }
        if (linhas.isEmpty()) {
            throw new ArquivoInvalidoException("O arquivo está vazio.");
        }
        if (linhas.get(0).startsWith("﻿")) {      // marca de UTF-8 gravada pelo Excel
            linhas.set(0, linhas.get(0).substring(1));
        }
        return linhas;
    }

    /** O cabeçalho (linha 1) precisa ter exatamente as colunas esperadas, na ordem. */
    public static void conferirCabecalho(List<String> linhas, String esperado) throws ArquivoInvalidoException {
        List<String> obtido;
        try {
            obtido = Csv.dividir(linhas.get(0));
        } catch (IllegalArgumentException e) {
            throw erroCabecalho(esperado);
        }
        List<String> colunas = List.of(esperado.split(String.valueOf(Csv.SEPARADOR)));
        if (obtido.size() != colunas.size()) {
            throw erroCabecalho(esperado);
        }
        for (int i = 0; i < colunas.size(); i++) {
            if (!obtido.get(i).trim().equalsIgnoreCase(colunas.get(i))) {
                throw erroCabecalho(esperado);
            }
        }
    }

    private static ArquivoInvalidoException erroCabecalho(String esperado) {
        return new ArquivoInvalidoException("Cabeçalho inválido na linha 1. Esperado: " + esperado);
    }
}
