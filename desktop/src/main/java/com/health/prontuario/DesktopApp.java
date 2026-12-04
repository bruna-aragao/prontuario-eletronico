package com.health.prontuario;

import com.health.prontuario.files.ArquivoConfiguracoes;
import com.health.prontuario.files.Configuracoes;
import com.health.prontuario.ui.LoginFrame;
import com.health.prontuario.ui.Mensagens;
import com.health.prontuario.ui.Tema;
import javax.swing.SwingUtilities;

/**
 * Ponto de entrada do cliente Swing.
 * Endereço da API: primeiro argumento, ou -Dapi.url=..., ou o salvo em config.bin, ou http://localhost:8080.
 */
public class DesktopApp {

    public static void main(String[] args) {
        ArquivoConfiguracoes arquivo = ArquivoConfiguracoes.padrao();
        ArquivoConfiguracoes.Carregamento lido = arquivo.carregar();
        Configuracoes config = lido.configuracoes();
        String url = args.length > 0 ? args[0] : System.getProperty("api.url");
        if (url != null && !url.isBlank()) {
            config = config.comEndereco(url);
        }
        Configuracoes inicial = config;
        Tema.instalar();
        SwingUtilities.invokeLater(() -> {
            if (lido.aviso() != null) {
                Mensagens.info(null, lido.aviso());
            }
            new LoginFrame(arquivo, inicial).setVisible(true);
        });
    }
}
