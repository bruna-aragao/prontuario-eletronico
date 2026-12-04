package com.health.prontuario.ui;

import com.health.prontuario.client.AlertaDto;
import com.health.prontuario.client.ApiClient;
import com.health.prontuario.client.ApiException;
import com.health.prontuario.client.PacienteDto;
import com.health.prontuario.client.SinalDto;
import com.health.prontuario.files.ImportadorLeituras;
import com.health.prontuario.files.LeituraCsv;
import com.health.prontuario.files.Linha;
import com.health.prontuario.files.LinhaRejeitada;
import com.health.prontuario.files.ResultadoLeitura;
import com.health.prontuario.util.Validacao;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import java.io.File;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.ListDataEvent;
import javax.swing.event.ListDataListener;

/**
 * Registro de sinais vitais completos e antropometria (IMC) organizado em grade responsiva.
 */
public class PainelSinais extends JPanel {

    private record Leitura(Integer frequencia, Integer saturacao, Double temperatura,
                           Integer paSistolica, Integer paDiastolica, Double pesoKg, Double alturaCm) { }

    private final ApiClient api;
    private final ModeloPacientes modelo;
    private final JTextField frequencia = new JTextField(8);
    private final JTextField saturacao = new JTextField(8);
    private final JTextField temperatura = new JTextField(8);
    private final JTextField paSistolica = new JTextField(8);
    private final JTextField paDiastolica = new JTextField(8);
    private final JTextField pesoKg = new JTextField(8);
    private final JTextField alturaCm = new JTextField(8);
    private final JButton registrar = new BotaoPrimario("Registrar e avaliar");
    private final JButton importar = new BotaoSecundario("Importar leituras (CSV)");
    private final JTextArea resultado = new JTextArea(5, 40);
    private final GraficoSinais graficoHistorico = new GraficoSinais();
    private final JTable tabelaHistorico = Tabelas.tabelaSinais();
    private final JLabel statusHistorico = new JLabel("Selecione um paciente para visualizar o histórico.");
    private int sequenciaHistorico = 0;
    private Long pacienteCarregadoId = null;

    public PainelSinais(ApiClient api, ModeloPacientes modelo) {
        super(new BorderLayout(10, 10));
        this.api = api;
        this.modelo = modelo;
        setBackground(Tema.FUNDO);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        Tema.estilizarCampos(frequencia, saturacao, temperatura, paSistolica, paDiastolica, pesoKg, alturaCm);
        Tema.placeholder(frequencia, "Ex.: 72 (20–250)");
        Tema.placeholder(saturacao, "Ex.: 98 (50–100)");
        Tema.placeholder(temperatura, "Ex.: 36.5 (30–45)");
        Tema.placeholder(paSistolica, "Ex.: 120");
        Tema.placeholder(paDiastolica, "Ex.: 80");
        Tema.placeholder(pesoKg, "Ex.: 70.5");
        Tema.placeholder(alturaCm, "Ex.: 175");

        JPanel conteudo = new JPanel();
        conteudo.setOpaque(false);
        conteudo.setLayout(new BoxLayout(conteudo, BoxLayout.Y_AXIS));

        // 1. Cabeçalho: Seletor de paciente + Ação em lote CSV
        JPanel barraTopo = new PainelCard(new GridBagLayout(), 10, 16);
        barraTopo.setAlignmentX(LEFT_ALIGNMENT);
        GridBagConstraints ct = new GridBagConstraints();
        ct.gridy = 0; ct.insets = new Insets(0, 0, 0, 10);
        ct.gridx = 0; ct.weightx = 1.0; ct.fill = GridBagConstraints.HORIZONTAL;
        barraTopo.add(new SeletorPaciente(api, modelo), ct);

        importar.setMnemonic(KeyEvent.VK_I);
        importar.setToolTipText("Colunas: " + ImportadorLeituras.CABECALHO);
        importar.addActionListener(e -> {
            File f = Arquivos.escolherParaAbrir(this, "Importar leituras (CSV)");
            if (f != null) {
                importar(f);
            }
        });
        ct.gridx = 1; ct.weightx = 0; ct.fill = GridBagConstraints.NONE; ct.insets = new Insets(0, 0, 0, 0);
        barraTopo.add(importar, ct);
        conteudo.add(barraTopo);
        conteudo.add(Box.createVerticalStrut(10));

        // 2. Card de formulário organizado em 2 grupos alinhados
        JPanel cardForm = new PainelCard(new GridBagLayout(), 16, 20);
        cardForm.setAlignmentX(LEFT_ALIGNMENT);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        c.anchor = GridBagConstraints.NORTHWEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1.0;

        JLabel tit1 = new JLabel("Sinais Vitais Principais");
        tit1.setFont(Tema.escolherFonte(Font.BOLD, 14));
        tit1.setForeground(Tema.PRIMARIA_ESCURA);
        c.gridx = 0; c.gridy = 0;
        cardForm.add(tit1, c);

        JPanel grupoVitais = new JPanel(new GridLayout(1, 3, 12, 0));
        grupoVitais.setOpaque(false);
        grupoVitais.add(Tema.campoComRotulo("Frequência cardíaca (bpm)", KeyEvent.VK_F, frequencia));
        grupoVitais.add(Tema.campoComRotulo("Saturação de O₂ (%)", KeyEvent.VK_S, saturacao));
        grupoVitais.add(Tema.campoComRotulo("Temperatura (°C)", KeyEvent.VK_T, temperatura));
        c.gridy = 1;
        cardForm.add(grupoVitais, c);

        c.gridy = 2; c.insets = new Insets(10, 6, 6, 6);
        cardForm.add(new JSeparator(), c);

        JLabel tit2 = new JLabel("Pressão Arterial & Antropometria (Cálculo de IMC)");
        tit2.setFont(Tema.escolherFonte(Font.BOLD, 14));
        tit2.setForeground(Tema.PRIMARIA_ESCURA);
        c.gridy = 3; c.insets = new Insets(2, 6, 4, 6);
        cardForm.add(tit2, c);

        JPanel grupoPaImc = new JPanel(new GridLayout(1, 4, 12, 0));
        grupoPaImc.setOpaque(false);
        grupoPaImc.add(Tema.campoComRotulo("PA Sistólica (mmHg)", KeyEvent.VK_P, paSistolica));
        grupoPaImc.add(Tema.campoComRotulo("PA Diastólica (mmHg)", KeyEvent.VK_D, paDiastolica));
        grupoPaImc.add(Tema.campoComRotulo("Peso (kg)", KeyEvent.VK_W, pesoKg));
        grupoPaImc.add(Tema.campoComRotulo("Altura (cm)", KeyEvent.VK_A, alturaCm));
        c.gridy = 4; c.insets = new Insets(4, 6, 6, 6);
        cardForm.add(grupoPaImc, c);

        JPanel rodapeForm = new JPanel(new BorderLayout(12, 0));
        rodapeForm.setOpaque(false);
        JLabel dica = new JLabel("<html>Informe ao menos um sinal ou medida. Alertas de pressão e IMC são avaliados automaticamente.</html>");
        dica.setForeground(Tema.TEXTO_SUAVE);
        dica.setFont(Tema.escolherFonte(Font.PLAIN, 12));
        rodapeForm.add(dica, BorderLayout.CENTER);

        registrar.setMnemonic(KeyEvent.VK_R);
        registrar.addActionListener(e -> registrar());
        JPanel wrapBtn = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        wrapBtn.setOpaque(false);
        wrapBtn.add(registrar);
        rodapeForm.add(wrapBtn, BorderLayout.EAST);

        c.gridy = 5; c.insets = new Insets(10, 6, 2, 6);
        cardForm.add(rodapeForm, c);
        conteudo.add(cardForm);
        conteudo.add(Box.createVerticalStrut(10));

        // 3. Card de resultado
        JPanel cardResultado = new PainelCard(new BorderLayout(8, 8), 14, 18);
        cardResultado.setAlignmentX(LEFT_ALIGNMENT);
        JLabel tituloResultado = new JLabel("Resultado da Avaliação Clínica");
        tituloResultado.setFont(Tema.escolherFonte(Font.BOLD, 15));
        tituloResultado.setForeground(Tema.PRIMARIA_ESCURA);
        cardResultado.add(tituloResultado, BorderLayout.NORTH);

        resultado.setEditable(false);
        resultado.setLineWrap(true);
        resultado.setWrapStyleWord(true);
        resultado.setBackground(new Color(0xF8FAFA));
        resultado.setForeground(Tema.TEXTO);
        resultado.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        resultado.setText("O resultado do registro de sinais vitais e eventuais alertas aparecerão aqui.");
        resultado.getAccessibleContext().setAccessibleName("Resultado da avaliação");
        JScrollPane scroll = new JScrollPane(resultado);
        scroll.setBorder(BorderFactory.createLineBorder(Tema.BORDA));
        scroll.setPreferredSize(new java.awt.Dimension(0, 120));
        cardResultado.add(scroll, BorderLayout.CENTER);
        conteudo.add(cardResultado);
        conteudo.add(Box.createVerticalStrut(10));

        conteudo.add(graficoHistorico);
        conteudo.add(Box.createVerticalStrut(10));
        // 4. Card de histórico completo de sinais vitais e IMC do paciente selecionado
        JPanel cardHistorico = new PainelCard(new BorderLayout(8, 8), 14, 18);
        cardHistorico.setAlignmentX(LEFT_ALIGNMENT);
        JPanel topoHist = new JPanel(new BorderLayout(8, 0));
        topoHist.setOpaque(false);
        JLabel titHist = new JLabel("Histórico de Medições & IMC do Paciente");
        titHist.setFont(Tema.escolherFonte(Font.BOLD, 15));
        titHist.setForeground(Tema.PRIMARIA_ESCURA);
        JButton atualizarHist = new BotaoSecundario("Atualizar histórico");
        atualizarHist.addActionListener(e -> carregarHistorico(true));
        topoHist.add(titHist, BorderLayout.WEST);
        topoHist.add(atualizarHist, BorderLayout.EAST);
        cardHistorico.add(topoHist, BorderLayout.NORTH);

        JScrollPane scrollHist = new JScrollPane(tabelaHistorico);
        scrollHist.setBorder(BorderFactory.createLineBorder(Tema.BORDA));
        scrollHist.setPreferredSize(new java.awt.Dimension(0, 180));
        cardHistorico.add(scrollHist, BorderLayout.CENTER);
        statusHistorico.setFont(Tema.escolherFonte(Font.PLAIN, 12));
        statusHistorico.setForeground(Tema.TEXTO_SUAVE);
        cardHistorico.add(statusHistorico, BorderLayout.SOUTH);
        conteudo.add(cardHistorico);

        modelo.addListDataListener(new ListDataListener() {
            @Override public void contentsChanged(ListDataEvent e) {
                SwingUtilities.invokeLater(() -> carregarHistorico(false));
            }
            @Override public void intervalAdded(ListDataEvent e) { }
            @Override public void intervalRemoved(ListDataEvent e) { }
        });

        add(Tema.scrollLimpo(conteudo), BorderLayout.CENTER);
    }

    @Override
    public void addNotify() {
        super.addNotify();
        carregarHistorico(true);
    }

    private void carregarHistorico(boolean forcar) {
        PacienteDto p = modelo.selecionado();
        if (p == null) {
            graficoHistorico.definirDados(List.of());
            Tabelas.modelo(tabelaHistorico).setRowCount(0);
            pacienteCarregadoId = null;
            statusHistorico.setText("Selecione um paciente para visualizar o histórico.");
            return;
        }
        if (!forcar && p.id() == (pacienteCarregadoId == null ? -1L : pacienteCarregadoId)) {
            return;
        }
        pacienteCarregadoId = p.id();
        int seq = ++sequenciaHistorico;
        statusHistorico.setText("Carregando medições anteriores...");
        Tarefas.executar(() -> api.listarSinais(p.id()), lista -> {
            if (seq == sequenciaHistorico) {
                graficoHistorico.definirDados(lista);
                Tabelas.preencherSinais(tabelaHistorico, lista);
                statusHistorico.setText(lista.isEmpty()
                        ? "Nenhuma medição registrada ainda para " + p.nome() + "."
                        : lista.size() + " medição(ões) encontrada(s).");
            }
        }, e -> {
            if (seq == sequenciaHistorico) {
                statusHistorico.setText("Não foi possível carregar o histórico: " + e.getMessage());
            }
        });
    }

    private Leitura lerCampos() {
        Integer fc = Validacao.inteiro("Frequência cardíaca", frequencia.getText(), 20, 250, "bpm");
        Integer spo2 = Validacao.inteiro("Saturação de O₂", saturacao.getText(), 50, 100, "%");
        Double temp = Validacao.decimal("Temperatura", temperatura.getText(), 30.0, 45.0, "°C");
        Integer sis = Validacao.inteiro("Pressão sistólica", paSistolica.getText(), 50, 260, "mmHg");
        Integer dia = Validacao.inteiro("Pressão diastólica", paDiastolica.getText(), 30, 160, "mmHg");
        Double peso = Validacao.decimal("Peso", pesoKg.getText(), 1.0, 400.0, "kg");
        Double alt = Validacao.decimal("Altura", alturaCm.getText(), 30.0, 250.0, "cm");
        if ((sis == null) != (dia == null)) {
            throw new IllegalArgumentException("Informe a pressão sistólica e a diastólica juntas.");
        }
        if (sis != null && sis <= dia) {
            throw new IllegalArgumentException("A pressão sistólica deve ser maior que a pressão diastólica.");
        }
        if (fc == null && spo2 == null && temp == null && sis == null && dia == null && peso == null && alt == null) {
            throw new IllegalArgumentException("Informe ao menos um sinal vital ou medida antropométrica.");
        }
        return new Leitura(fc, spo2, temp, sis, dia, peso, alt);
    }

    private void registrar() {
        PacienteDto paciente = modelo.selecionado();
        if (paciente == null) {
            Mensagens.erro(this, "Selecione um paciente antes de registrar os sinais.");
            return;
        }
        Leitura leitura;
        try {
            leitura = lerCampos();
        } catch (IllegalArgumentException e) {
            Mensagens.erro(this, e.getMessage());
            return;
        }
        resultado.setText("Registrando...");
        Tarefas.executar(
                () -> api.registrarSinal(paciente.id(), leitura.frequencia(), leitura.saturacao(),
                        leitura.temperatura(), leitura.paSistolica(), leitura.paDiastolica(),
                        leitura.pesoKg(), leitura.alturaCm(), null),
                r -> {
                    StringBuilder sb = new StringBuilder("Leitura registrada para ")
                            .append(paciente.nome()).append(" às ")
                            .append(Formatos.hora(Instant.now())).append(".\n");
                    if (leitura.pesoKg() != null && leitura.alturaCm() != null) {
                        double h = leitura.alturaCm() / 100.0;
                        double imc = Math.round((leitura.pesoKg() / (h * h)) * 10.0) / 10.0;
                        sb.append("IMC calculado: ").append(imc).append(" kg/m²\n");
                    }
                    sb.append("\n");
                    if (r.alertas().isEmpty()) {
                        sb.append("Nenhum alerta gerado.");
                    } else {
                        sb.append(r.alertas().size()).append(" alerta(s) gerado(s):\n");
                        for (AlertaDto a : r.alertas()) {
                            sb.append("• [").append(a.severidade()).append("] ")
                              .append(a.justificativa()).append("  (regra ").append(a.regra()).append(")\n");
                        }
                    }
                    resultado.setText(sb.toString());
                    frequencia.setText("");
                    saturacao.setText("");
                    temperatura.setText("");
                    paSistolica.setText("");
                    paDiastolica.setText("");
                    pesoKg.setText("");
                    alturaCm.setText("");
                    frequencia.requestFocusInWindow();
                    carregarHistorico(true);
                },
                e -> {
                    resultado.setText("Não foi possível registrar a leitura.");
                    Mensagens.erro(this, e.getMessage());
                },
                registrar);
    }

    /** Envia cada leitura do CSV para a API (em segundo plano) e resume os alertas gerados. */
    public void importar(File arquivo) {
        resultado.setText("Importando " + arquivo.getName() + "...");
        Tarefas.executar(() -> {
            ResultadoLeitura<LeituraCsv> lido = ImportadorLeituras.ler(arquivo);
            List<LinhaRejeitada> rejeitadas = new ArrayList<>(lido.rejeitadas());
            int enviadas = 0;
            int alertas = 0;
            for (Linha<LeituraCsv> l : lido.validas()) {
                LeituraCsv v = l.valor();
                try {
                    alertas += api.registrarSinal(v.pacienteId(), v.frequencia(), v.saturacao(),
                            v.temperatura(), v.pressaoSistolica(), v.pressaoDiastolica(),
                            v.pesoKg(), v.alturaCm(), v.medidoEm()).alertas().size();
                    enviadas++;
                } catch (ApiException e) {
                    if (e.getStatus() == 0) {
                        throw new ApiException(0, "Importação interrompida após " + enviadas
                                + " leitura(s). " + e.getMessage());
                    }
                    rejeitadas.add(new LinhaRejeitada(l.numero(), l.conteudo(), e.getMessage().replace('\n', ' ')));
                }
            }
            rejeitadas.sort(java.util.Comparator.comparingInt(LinhaRejeitada::numero));
            return new Object[] {enviadas, alertas, lido.totalLido(), rejeitadas};
        }, r -> {
            @SuppressWarnings("unchecked")
            List<LinhaRejeitada> rejeitadas = (List<LinhaRejeitada>) r[3];
            String resumo = "Arquivo: " + arquivo.getName() + "\n" + r[2] + " linha(s) de dados lida(s): "
                    + r[0] + " leitura(s) registrada(s) gerando " + r[1] + " alerta(s); "
                    + rejeitadas.size() + " rejeitada(s).";
            resultado.setText(resumo.substring(resumo.indexOf('\n') + 1));
            carregarHistorico(true);
            Arquivos.mostrarResumo(this, "Importação de leituras", resumo, rejeitadas);
        }, e -> {
            resultado.setText("Não foi possível importar o arquivo.");
            Mensagens.erro(this, e.getMessage());
        }, importar, registrar);
    }
}
