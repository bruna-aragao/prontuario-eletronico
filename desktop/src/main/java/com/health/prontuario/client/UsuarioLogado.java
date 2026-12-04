package com.health.prontuario.client;

/** Quem está autenticado. pacienteId só vem preenchido para o perfil PACIENTE vinculado a um prontuário. */
public record UsuarioLogado(String login, String perfil, Long pacienteId) { }
