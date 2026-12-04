package com.health.prontuario.files;

/** Linha válida do arquivo já convertida para o tipo de dado (guarda o número para relatar erros depois). */
public record Linha<T>(int numero, String conteudo, T valor) { }
