package com.health.prontuario.files;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * Lê e grava config.bin (arquivo binário versionado).
 * Layout, nesta ordem (DataOutputStream, big-endian):
 *   int    magia  = 0x50524346 ("PRCF")
 *   int    versao = 1
 *   UTF    enderecoApi
 *   int    intervaloAlertasSeg
 *   UTF    ultimoUsuario ("" quando não há)
 * Arquivo ausente, corrompido ou de outra versão não derruba o programa: volta ao padrão e avisa.
 */
public final class ArquivoConfiguracoes {

    static final int MAGIA = 0x50524346;

    /** Resultado de carregar: as configurações a usar e um aviso (null quando tudo certo). */
    public record Carregamento(Configuracoes configuracoes, String aviso) { }

    private final File arquivo;

    public ArquivoConfiguracoes(File arquivo) {
        this.arquivo = arquivo;
    }

    /** Pasta do usuário (~/.prontuario-eletronico/config.bin) ou o caminho de -Dprontuario.config=... */
    public static ArquivoConfiguracoes padrao() {
        String personalizado = System.getProperty("prontuario.config");
        File f = personalizado != null && !personalizado.isBlank()
                ? new File(personalizado)
                : new File(new File(System.getProperty("user.home"), ".prontuario-eletronico"), "config.bin");
        return new ArquivoConfiguracoes(f);
    }

    public File getArquivo() {
        return arquivo;
    }

    public Carregamento carregar() {
        if (!arquivo.isFile()) {
            return new Carregamento(Configuracoes.padrao(), null);
        }
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(arquivo)))) {
            if (in.readInt() != MAGIA) {
                throw new IOException("o arquivo não é um config.bin do sistema");
            }
            int versao = in.readInt();
            if (versao != Configuracoes.VERSAO) {
                throw new IOException("versão " + versao + " não é suportada (esperada: "
                        + Configuracoes.VERSAO + ")");
            }
            String endereco = in.readUTF();
            int intervalo = in.readInt();
            String usuario = in.readUTF();
            return new Carregamento(new Configuracoes(endereco, intervalo, usuario), null);
        } catch (IOException | IllegalArgumentException e) {
            String motivo = e.getMessage() != null ? e.getMessage() : "arquivo incompleto";
            return new Carregamento(Configuracoes.padrao(),
                    "Não foi possível ler as configurações salvas (" + motivo + "). Usando os valores padrão.");
        }
    }

    /** Grava num arquivo temporário e troca pelo definitivo, para nunca deixar config.bin pela metade. */
    public void salvar(Configuracoes c) throws IOException {
        File pasta = arquivo.getAbsoluteFile().getParentFile();
        if (!pasta.isDirectory() && !pasta.mkdirs()) {
            throw new IOException("Não foi possível criar a pasta " + pasta.getPath());
        }
        File temporario = new File(pasta, arquivo.getName() + ".tmp");
        try (DataOutputStream out = new DataOutputStream(
                new BufferedOutputStream(new FileOutputStream(temporario)))) {
            out.writeInt(MAGIA);
            out.writeInt(Configuracoes.VERSAO);
            out.writeUTF(c.enderecoApi());
            out.writeInt(c.intervaloAlertasSeg());
            out.writeUTF(c.ultimoUsuario() == null ? "" : c.ultimoUsuario());
        }
        try {
            Files.move(temporario.toPath(), arquivo.toPath(),
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temporario.toPath(), arquivo.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
