package com.health.prontuario.client;

/** Dados do usuário autenticado e informações cadastrais/clínicas do perfil. */
public record UsuarioLogado(
        String login,
        String perfil,
        Long pacienteId,
        String nomeExibicao,
        String email,
        String telefone,
        String registroProfissional,
        String tipoSanguineo,
        String alergias,
        String comorbidades,
        String contatoEmergencia,
        String endereco) {

    public UsuarioLogado(String login, String perfil, Long pacienteId) {
        this(login, perfil, pacienteId, login, null, null, null, null, null, null, null, null);
    }
}
