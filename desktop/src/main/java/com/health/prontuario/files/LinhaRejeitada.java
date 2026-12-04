package com.health.prontuario.files;

/** Linha do arquivo que não foi aproveitada, com o motivo. numero conta a partir da linha 1 do arquivo. */
public record LinhaRejeitada(int numero, String conteudo, String motivo) { }
