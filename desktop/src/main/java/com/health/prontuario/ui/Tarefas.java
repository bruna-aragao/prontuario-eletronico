package com.health.prontuario.ui;

import com.health.prontuario.client.ApiException;
import com.health.prontuario.files.ArquivoInvalidoException;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.AbstractButton;
import javax.swing.SwingWorker;

/**
 * Executa chamadas à API fora da thread de eventos do Swing, para a janela não travar.
 * Os callbacks de sucesso e falha rodam na thread de eventos, então podem mexer na tela.
 */
public final class Tarefas {

    @FunctionalInterface
    public interface Trabalho<T> {
        T executar() throws Exception;
    }

    private Tarefas() { }

    /** Os botões informados ficam desabilitados enquanto a chamada está em andamento. */
    public static <T> void executar(Trabalho<T> trabalho, Consumer<T> sucesso,
                                    Consumer<ApiException> falha, AbstractButton... desabilitar) {
        for (AbstractButton b : desabilitar) {
            b.setEnabled(false);
        }
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return trabalho.executar();
            }

            @Override
            protected void done() {
                for (AbstractButton b : desabilitar) {
                    b.setEnabled(true);
                }
                try {
                    sucesso.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    if (causa instanceof ApiException a) {
                        falha.accept(a);
                    } else if (causa instanceof ArquivoInvalidoException f) {
                        falha.accept(new ApiException(0, f.getMessage()));
                    } else {
                        falha.accept(new ApiException(0, "Erro inesperado: " + causa));
                    }
                }
            }
        }.execute();
    }
}
