package com.health.prontuario.dto;

/** Quem está logado. pacienteId só vem preenchido para o perfil PACIENTE vinculado a um prontuário. */
public record MeResponse(String login, String perfil, Long pacienteId) { }
