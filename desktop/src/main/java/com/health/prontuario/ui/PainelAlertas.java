package com.health.prontuario.ui;

import com.health.prontuario.client.AlertaDto;
import com.health.prontuario.client.ApiClient;
import com.health.prontuario.client.PacienteDto;
import com.health.prontuario.files.ArquivoInvalidoException;
import com.health.prontuario.files.ExportadorAlertas;
import java.io.File;
import java.util.ArrayList;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.event.KeyEvent;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.Timer;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Painel de alertas. Consulta a API a cada 5 segundos enquanto está visível (polling),
 * então um alerta novo aparece em poucos segundos, dentro do limite de 5 s do contrato.
 */
public class PainelAlertas extends JPanel {

    private final ApiClient api;
    private final ModeloPacientes modelo;
    private final JTable tabela = Tabelas.somenteLeitura(
            "Horário", "Paciente", "Severidade", "Regra", "Justificativa");
    private final JCheckBox filtrar = new JCheckBox("Mostrar só o paciente selecionado");
    private final JButton atualizar = new JButton("Atualizar agora");
    private final JButton exportar = new JButton("Exportar CSV");
    private final JLabel status = new JLabel("Carregando...");
    private final Timer timer;

    private boolean carregando = false;
    private long maiorIdVisto = -1;
    private Long filtroAnterior = null;
    private List<AlertaDto> ultimaLista = new ArrayList<>();

    /** @param intervaloSeg de quantos em quantos segundos o painel consulta a API (config.bin) */
    public PainelAlertas(ApiClient api, ModeloPacientes modelo, int intervaloSeg) {
        super(new BorderLayout(8, 8));
        this.api = api;
        this.modelo = modelo;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel topo = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filtrar.setMnemonic(KeyEvent.VK_S);
        filtrar.addActionListener(e -> atualizar());
        modelo.addListDataListener(new javax.swing.event.ListDataListener() {
            @Override public void contentsChanged(javax.swing.event.ListDataEvent e) {
                if (filtrar.isSelected()) atualizar();
            }
            @Override public void intervalAdded(javax.swing.event.ListDataEvent e) { }
            @Override public void intervalRemoved(javax.swing.event.ListDataEvent e) { }
        });
        atualizar.setMnemonic(KeyEvent.VK_A);
        atualizar.addActionListener(e -> atualizar());
        topo.add(filtrar);
        exportar.setMnemonic(KeyEvent.VK_E);
        exportar.setToolTipText("Grava em CSV os alertas que estão na tabela");
        exportar.addActionListener(e -> {
            File destino = Arquivos.escolherParaSalvar(this, "Exportar alertas (CSV)", "alertas.csv");
            if (destino != null) {
                exportar(destino);
            }
        });
        topo.add(atualizar);
        topo.add(exportar);
        topo.add(status);
        add(topo, BorderLayout.NORTH);

        tabela.getColumnModel().getColumn(0).setPreferredWidth(140);
        tabela.getColumnModel().getColumn(1).setPreferredWidth(160);
        tabela.getColumnModel().getColumn(2).setPreferredWidth(110);
        tabela.getColumnModel().getColumn(3).setPreferredWidth(200);
        tabela.getColumnModel().getColumn(4).setPreferredWidth(420);
        tabela.getColumnModel().getColumn(2).setCellRenderer(new SeveridadeRenderer());
        tabela.getAccessibleContext().setAccessibleName("Lista de alertas");
        add(new JScrollPane(tabela), BorderLayout.CENTER);

        timer = new Timer(intervaloSeg * 1000, e -> {
            if (isShowing()) {
                atualizar();
            }
        });
    }

    @Override
    public void addNotify() {
        super.addNotify();
        timer.start();
        atualizar();
    }

    @Override
    public void removeNotify() {
        timer.stop();
        super.removeNotify();
    }

    /** A cor ajuda, mas o texto da severidade sempre aparece (não depende só de cor). */
    private static class SeveridadeRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object valor, boolean selecionada,
                                                       boolean foco, int linha, int coluna) {
            Component c = super.getTableCellRendererComponent(t, valor, selecionada, foco, linha, coluna);
            if (!selecionada) {
                c.setForeground(Color.BLACK);
                setHorizontalAlignment(CENTER);
                c.setBackground(switch (String.valueOf(valor)) {
                    case "ALTA" -> new Color(0xF5B8B8);
                    case "MEDIA" -> new Color(0xFFE08A);
                    default -> new Color(0xCDEBCD);
                });
            }
            return c;
        }
    }

    private void atualizar() {
        if (carregando) {
            return;
        }
        PacienteDto selecionado = modelo.selecionado();
        Long filtro = filtrar.isSelected() && selecionado != null ? selecionado.id() : null;
        if (!Objects.equals(filtro, filtroAnterior)) {
            maiorIdVisto = -1;           // outro filtro: não conta alerta "novo"
            filtroAnterior = filtro;
        }
        carregando = true;
        Tarefas.executar(() -> api.listarAlertas(filtro), lista -> {
            carregando = false;
            ultimaLista = lista;
            mostrar(lista);
        }, e -> {
            carregando = false;
            status.setText("Falha ao atualizar: " + e.getMessage());
        });
    }

    private void mostrar(List<AlertaDto> lista) {
        DefaultTableModel m = Tabelas.modelo(tabela);
        m.setRowCount(0);
        long maior = maiorIdVisto;
        int novos = 0;
        for (AlertaDto a : lista) {
            m.addRow(new Object[] {Formatos.dataHora(a.criadoEm()), a.pacienteNome(), a.severidade(),
                    a.regra(), a.justificativa()});
            if (maiorIdVisto >= 0 && a.id() > maiorIdVisto) {
                novos++;
            }
            maior = Math.max(maior, a.id());
        }
        maiorIdVisto = maior;
        String texto = "Atualizado às " + Formatos.hora(Instant.now()) + " | " + lista.size() + " alerta(s)";
        if (novos > 0) {
            texto += " | " + novos + " novo(s) desde a última atualização";
        }
        status.setText(texto);
    }

    /** Muda o intervalo da consulta periódica (vale já na próxima rodada). */
    public void definirIntervalo(int segundos) {
        timer.setDelay(segundos * 1000);
        timer.restart();
    }

    /** Grava em CSV os alertas que estão na tabela agora. */
    public void exportar(File destino) {
        List<AlertaDto> copia = new ArrayList<>(ultimaLista);
        Tarefas.executar(() -> ExportadorAlertas.exportar(copia, destino),
                n -> Mensagens.info(this, n + " alerta(s) exportado(s) para " + destino.getName() + "."),
                e -> Mensagens.erro(this, e.getMessage()), exportar);
    }
}
