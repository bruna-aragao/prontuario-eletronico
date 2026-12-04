package com.health.prontuario.files;

/**
 * Preferências do cliente guardadas em config.bin. Nunca guardam senha nem dados de pacientes.
 *
 * @param enderecoApi          endereço da API (ex.: http://localhost:8080)
 * @param intervaloAlertasSeg  de quantos em quantos segundos o painel de alertas consulta a API (2 a 60)
 * @param ultimoUsuario        último login usado (só o nome), ou null
 */
public record Configuracoes(String enderecoApi, int intervaloAlertasSeg, String ultimoUsuario) {

    /** Versão do formato gravado no arquivo. Aumente ao mudar os campos de {@link ArquivoConfiguracoes}. */
    public static final int VERSAO = 1;
    public static final int INTERVALO_MIN = 2;
    public static final int INTERVALO_MAX = 60;

    public Configuracoes {
        if (enderecoApi == null || enderecoApi.isBlank()) {
            throw new IllegalArgumentException("Endereço da API é obrigatório.");
        }
        enderecoApi = enderecoApi.trim();
        if (intervaloAlertasSeg < INTERVALO_MIN || intervaloAlertasSeg > INTERVALO_MAX) {
            throw new IllegalArgumentException("O intervalo de atualização dos alertas deve ficar entre "
                    + INTERVALO_MIN + " e " + INTERVALO_MAX + " segundos.");
        }
        ultimoUsuario = (ultimoUsuario == null || ultimoUsuario.isBlank()) ? null : ultimoUsuario.trim();
    }

    public static Configuracoes padrao() {
        return new Configuracoes("http://localhost:8080", 5, null);
    }

    public Configuracoes comEndereco(String novo) {
        return new Configuracoes(novo, intervaloAlertasSeg, ultimoUsuario);
    }

    public Configuracoes comIntervalo(int segundos) {
        return new Configuracoes(enderecoApi, segundos, ultimoUsuario);
    }

    public Configuracoes comUltimoUsuario(String login) {
        return new Configuracoes(enderecoApi, intervaloAlertasSeg, login);
    }
}
