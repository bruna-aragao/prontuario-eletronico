package com.health.prontuario.files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.nio.file.Files;
import org.junit.jupiter.api.Test;

class ArquivoConfiguracoesTest {

    private static ArquivoConfiguracoes novo() throws Exception {
        File pasta = Files.createTempDirectory("config").toFile();
        pasta.deleteOnExit();
        return new ArquivoConfiguracoes(new File(pasta, "dados/config.bin"));   // subpasta ainda não existe
    }

    @Test
    void salvarFecharERecuperarDevolveAsMesmasConfiguracoes() throws Exception {
        ArquivoConfiguracoes arq = novo();
        Configuracoes original = new Configuracoes("http://servidor:9000", 15, "medico");
        arq.salvar(original);                                  // cria a pasta e o arquivo

        ArquivoConfiguracoes outraInstancia = new ArquivoConfiguracoes(arq.getArquivo());   // "reabre o programa"
        ArquivoConfiguracoes.Carregamento c = outraInstancia.carregar();
        assertEquals(original, c.configuracoes());
        assertNull(c.aviso());
    }

    @Test
    void ultimoUsuarioNuloVoltaNulo() throws Exception {
        ArquivoConfiguracoes arq = novo();
        arq.salvar(Configuracoes.padrao());
        assertNull(arq.carregar().configuracoes().ultimoUsuario());
    }

    @Test
    void salvarDeNovoSubstituiOConteudoSemDeixarTemporario() throws Exception {
        ArquivoConfiguracoes arq = novo();
        arq.salvar(Configuracoes.padrao().comIntervalo(10));
        arq.salvar(Configuracoes.padrao().comIntervalo(30));
        assertEquals(30, arq.carregar().configuracoes().intervaloAlertasSeg());
        File temporario = new File(arq.getArquivo().getParentFile(), "config.bin.tmp");
        assertTrue(!temporario.exists());
    }

    @Test
    void arquivoAusenteUsaPadraoSemAviso() throws Exception {
        ArquivoConfiguracoes.Carregamento c = novo().carregar();
        assertEquals(Configuracoes.padrao(), c.configuracoes());
        assertNull(c.aviso());
    }

    @Test
    void arquivoCorrompidoOuTruncadoOuDeOutroTipoVoltaAoPadraoComAviso() throws Exception {
        ArquivoConfiguracoes arq = novo();
        arq.salvar(new Configuracoes("http://x:1", 20, "ana"));
        byte[] bom = Files.readAllBytes(arq.getArquivo().toPath());

        // truncado
        Files.write(arq.getArquivo().toPath(), java.util.Arrays.copyOf(bom, bom.length - 6));
        ArquivoConfiguracoes.Carregamento truncado = arq.carregar();
        assertEquals(Configuracoes.padrao(), truncado.configuracoes());
        assertTrue(truncado.aviso().contains("padrão"));

        // lixo / outro formato
        Files.writeString(arq.getArquivo().toPath(), "isto é texto, não um config.bin");
        assertTrue(arq.carregar().aviso().contains("config.bin"));
    }

    @Test
    void versaoDesconhecidaEIntervaloForaDaFaixaSaoRecusados() throws Exception {
        ArquivoConfiguracoes arq = novo();
        arq.getArquivo().getParentFile().mkdirs();
        escrever(arq.getArquivo(), 99, "http://x", 5, "");
        ArquivoConfiguracoes.Carregamento v = arq.carregar();
        assertTrue(v.aviso().contains("versão 99"));
        assertEquals(Configuracoes.padrao(), v.configuracoes());

        escrever(arq.getArquivo(), Configuracoes.VERSAO, "http://x", 1000, "");
        ArquivoConfiguracoes.Carregamento i = arq.carregar();
        assertTrue(i.aviso().contains("intervalo"));
    }

    private static void escrever(File f, int versao, String endereco, int intervalo, String usuario) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeInt(ArquivoConfiguracoes.MAGIA);
            out.writeInt(versao);
            out.writeUTF(endereco);
            out.writeInt(intervalo);
            out.writeUTF(usuario);
        }
        Files.write(f.toPath(), bytes.toByteArray());
    }

    @Test
    void configuracoesInvalidasNemSaoCriadas() {
        assertThrows(IllegalArgumentException.class, () -> new Configuracoes(" ", 5, null));
        assertThrows(IllegalArgumentException.class, () -> new Configuracoes("http://x", 1, null));
        assertThrows(IllegalArgumentException.class, () -> new Configuracoes("http://x", 61, null));
        assertEquals(2, new Configuracoes("http://x", 2, null).intervaloAlertasSeg());     // limites valem
        assertEquals(60, new Configuracoes("http://x", 60, null).intervaloAlertasSeg());
    }
}
