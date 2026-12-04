package com.health.prontuario.client;

import java.time.Instant;

/** Linha do histórico. nota é null para quem não é médico; anexoNome só existe em exames. */
public record RegistroDto(long id, String tipo, String titulo, String detalhe, String unidade,
                          String responsavel, Instant criadoEm, String nota,
                          String anexoNome, Long anexoTamanho) { }
