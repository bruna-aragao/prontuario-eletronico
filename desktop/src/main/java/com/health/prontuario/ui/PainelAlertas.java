package com.health.prontuario.ui;

import com.health.prontuario.client.AlertaDto;
import com.health.prontuario.client.ApiClient;
import com.health.prontuario.client.PacienteDto;
import com.health.prontuario.files.ExportadorAlertas;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import java.io.File;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.Timer;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Painel de alertas clínicos com seletor de paciente integrado, status posicionado na base
 * e tooltip completo na coluna de justificativa.
 */
public class PainelAlertas extends JPanel {

    private final ApiClient api;
    private final ModeloPacientes modelo;
    private final JTable tabela = Tabelas.somenteLeitura(
            "Horário", "Paciente", "Severidade", "Regra", "Justificativa");
    private final JCheckBox filtrar = new JCheckBox("Mostrar só o paciente selecionado");
    private final JButton atualizar = new BotaoPrimario("Atualizar agora");
    private final JButton exportar = new BotaoSecundario("Exportar CSV");
    private final JLabel status = new JLabel("Carregando...");
    private final JLabel kpiTotal = new JLabel("0");
    private final JLabel kpiAlta = new JLabel("0");
    private final JLabel kpiMedia = new JLabel("0");
    private final Timer timer;

    private boolean carregando = false;
    private long maiorIdVisto = -1;
    private Long filtroAnterior = null;
    private List<AlertaDto> ultimaLista = new ArrayList<>();

    public PainelAlertas(ApiClient api, ModeloPacientes modelo, int intervaloSeg) {
        super(new BorderLayout(10, 10));
        this.api = api;
        this.modelo = modelo;
        setBackground(Tema.FUNDO);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel topo = new PainelCard(new GridBagLayout(), 10, 16);
        GridBagConstraints ct = new GridBagConstraints();
        ct.insets = new Insets(2, 0, 4, 0);
        ct.fill = GridBagConstraints.HORIZONTAL;
        ct.weightx = 1.0;
        ct.gridx = 0; ct.gridy = 0;
        topo.add(new SeletorPaciente(api, modelo), ct);

        filtrar.setOpaque(false);
        filtrar.setFont(Tema.escolherFonte(Font.BOLD, 13));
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
        exportar.setMnemonic(KeyEvent.VK_E);
        exportar.setToolTipText("Grava em CSV os alertas que estão na tabela");
        exportar.addActionListener(e -> {
            File destino = Arquivos.escolherParaSalvar(this, "Exportar alertas (CSV)", "alertas.csv");
            if (destino != null) {
                exportar(destino);
            }
        });

        JPanel linhaAcoes = new JPanel(new BorderLayout(8, 0));
        linhaAcoes.setOpaque(false);
        linhaAcoes.add(filtrar, BorderLayout.WEST);
        JPanel dir = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        dir.setOpaque(false);
        dir.add(exportar);
        dir.add(atualizar);
        linhaAcoes.add(dir, BorderLayout.EAST);

        ct.gridy = 1; ct.insets = new Insets(4, 0, 0, 0);
        topo.add(linhaAcoes, ct);

        JPanel kpis = new JPanel(new java.awt.GridLayout(1, 3, 10, 0));
        kpis.setOpaque(false);
        kpis.add(criarKpiCard("TOTAL DE ALERTAS", kpiTotal, Tema.PRIMARIA_CLARA, Tema.PRIMARIA, Tema.PRIMARIA_ESCURA));
        kpis.add(criarKpiCard("CRÍTICOS (ALTA)", kpiAlta, Tema.ALERTA_FUNDO, Tema.ALERTA_BORDA, Tema.ERRO));
        kpis.add(criarKpiCard("ATENÇÃO (MÉDIA)", kpiMedia, Tema.AVISO_FUNDO, Tema.AVISO_BORDA, new Color(0xB45309)));

        JPanel topoGeral = new JPanel(new BorderLayout(0, 10));
        topoGeral.setOpaque(false);
        topoGeral.add(topo, BorderLayout.NORTH);
        topoGeral.add(kpis, BorderLayout.CENTER);
        add(topoGeral, BorderLayout.NORTH);

        tabela.getColumnModel().getColumn(0).setPreferredWidth(140);
        tabela.getColumnModel().getColumn(1).setPreferredWidth(160);
        tabela.getColumnModel().getColumn(2).setPreferredWidth(110);
        tabela.getColumnModel().getColumn(3).setPreferredWidth(190);
        tabela.getColumnModel().getColumn(4).setPreferredWidth(410);
        tabela.getColumnModel().getColumn(2).setCellRenderer(new Tabelas.PillRenderer(s -> switch (s) {
            case "ALTA" -> new Color[] {new Color(0xFAD2D2), Tema.ERRO};
            case "MEDIA" -> new Color[] {new Color(0xFEF0B3), new Color(0x92400E)};
            default -> new Color[] {Tema.LIMA, Tema.PRIMARIA_ESCURA};
        }));
        tabela.getColumnModel().getColumn(4).setCellRenderer(new TooltipRenderer());
        tabela.getAccessibleContext().setAccessibleName("Lista de alertas");

        JPanel centro = new PainelCard(new BorderLayout(8, 8), 12, 14);
        JScrollPane scroll = new JScrollPane(tabela);
        scroll.setBorder(BorderFactory.createLineBorder(Tema.BORDA));
        centro.add(scroll, BorderLayout.CENTER);
        status.setFont(Tema.escolherFonte(Font.PLAIN, 12));
        status.setForeground(Tema.TEXTO_SUAVE);
        JPanel barraStatus = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        barraStatus.setOpaque(false);
        barraStatus.add(new Animacoes.PulsoIndicador(Tema.PRIMARIA));
        barraStatus.add(status);
        centro.add(barraStatus, BorderLayout.SOUTH);
        add(centro, BorderLayout.CENTER);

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

    private static JPanel criarKpiCard(String titulo, JLabel valor, Color fundo, Color borda, Color texto) {
        JPanel card = new PainelCard(new BorderLayout(0, 2), 10, 14, fundo, borda);
        JLabel rotulo = new JLabel(titulo);
        rotulo.setFont(Tema.escolherFonte(Font.BOLD, 10));
        rotulo.setForeground(texto);
        valor.setFont(Tema.escolherFonte(Font.BOLD, 22));
        valor.setForeground(texto);
        card.add(rotulo, BorderLayout.NORTH);
        card.add(valor, BorderLayout.CENTER);
        return card;
    }

    private static class TooltipRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object valor, boolean selecionada,
                                                       boolean foco, int linha, int coluna) {
            JComponent c = (JComponent) super.getTableCellRendererComponent(t, valor, selecionada, foco, linha, coluna);
            c.setToolTipText(valor == null ? null : String.valueOf(valor));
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
            maiorIdVisto = -1;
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
        int altas = 0;
        int medias = 0;
        for (AlertaDto a : lista) {
            m.addRow(new Object[] {Formatos.dataHora(a.criadoEm()), a.pacienteNome(), a.severidade(),
                    a.regra(), a.justificativa()});
            if ("ALTA".equals(a.severidade())) altas++;
            else if ("MEDIA".equals(a.severidade())) medias++;
            if (maiorIdVisto >= 0 && a.id() > maiorIdVisto) {
                novos++;
            }
            maior = Math.max(maior, a.id());
        }
        kpiTotal.setText(String.valueOf(lista.size()));
        kpiAlta.setText(String.valueOf(altas));
        kpiMedia.setText(String.valueOf(medias));
        maiorIdVisto = maior;
        String texto = "Atualizado às " + Formatos.hora(Instant.now()) + "  •  " + lista.size() + " alerta(s)";
        if (novos > 0) {
            texto += "  •  " + novos + " novo(s)";
        }
        status.setText(texto);
    }

    public void definirIntervalo(int segundos) {
        timer.setDelay(segundos * 1000);
        timer.restart();
    }

    public void exportar(File destino) {
        List<AlertaDto> copia = new ArrayList<>(ultimaLista);
        Tarefas.executar(() -> ExportadorAlertas.exportar(copia, destino),
                n -> Mensagens.info(this, n + " alerta(s) exportado(s) para " + destino.getName() + "."),
                e -> Mensagens.erro(this, e.getMessage()), exportar);
    }
}
