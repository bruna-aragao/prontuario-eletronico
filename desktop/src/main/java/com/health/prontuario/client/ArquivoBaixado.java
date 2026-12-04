package com.health.prontuario.client;

/** Arquivo recebido da API (anexo de exame). */
public record ArquivoBaixado(String nome, byte[] conteudo) { }
