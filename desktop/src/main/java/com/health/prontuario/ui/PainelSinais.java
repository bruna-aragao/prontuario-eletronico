package com.health.prontuario.ui;

import com.health.prontuario.client.ApiClient;
import com.health.prontuario.client.ApiException;
import com.health.prontuario.files.ImportadorLeituras;
import com.health.prontuario.files.LeituraCsv;
import com.health.prontuario.files.Linha;
import com.health.prontuario.files.LinhaRejeitada;
import com.health.prontuario.files.ResultadoLeitura;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import com.health.prontuario.client.AlertaDto;
import com.health.prontuario.client.PacienteDto;
import com.health.prontuario.util.Validacao;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.KeyEvent;
import java.time.Instant;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

/** Registro de sinais vitais (recepção ou médico). A API aplica as regras e devolve os alertas. */
public class PainelSinais extends JPanel {

    private record Leitura(Integer frequencia, Integer saturacao, Double temperatura) { }

    private final ApiClient api;
    private final ModeloPacientes modelo;
    private final JTextField frequencia = new JTextField(6);
    private final JTextField saturacao = new JTextField(6);
    private final JTextField temperatura = new JTextField(6);
    private final JButton registrar = new BotaoPrimario("Registrar e avaliar");
    private final JButton importar = new JButton("Importar leituras (CSV)");
    private final JTextArea resultado = new JTextArea(8, 40);

    public PainelSinais(ApiClient api, ModeloPacientes modelo) {
        super(new BorderLayout(8, 8));
        this.api = api;
        this.modelo = modelo;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel topo = new JPanel();
        topo.setLayout(new BoxLayout(topo, BoxLayout.Y_AXIS));
        topo.add(new SeletorPaciente(api, modelo));

        JPanel campos = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        adicionar(campos, "Frequência cardíaca (bpm)", KeyEvent.VK_F, frequencia);
        adicionar(campos, "Saturação de O₂ (%)", KeyEvent.VK_S, saturacao);
        adicionar(campos, "Temperatura (°C)", KeyEvent.VK_T, temperatura);
        registrar.setMnemonic(KeyEvent.VK_R);
        registrar.addActionListener(e -> registrar());
        campos.add(registrar);
        topo.add(campos);

        importar.setMnemonic(KeyEvent.VK_I);
        importar.setToolTipText("Colunas: " + ImportadorLeituras.CABECALHO);
        importar.addActionListener(e -> {
            File f = Arquivos.escolherParaAbrir(this, "Importar leituras (CSV)");
            if (f != null) {
                importar(f);
            }
        });
        JPanel linhaImportar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        linhaImportar.add(importar);
        linhaImportar.add(new JLabel("Cada linha traz o número do paciente (paciente_id)."));
        topo.add(linhaImportar);

        JLabel dica = new JLabel("Preencha ao menos um sinal. Valores aceitos: 20 a 250 bpm, "
                + "50 a 100 % e 30 a 45 °C. Dados fictícios.");
        dica.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
        topo.add(dica);
        topo.add(Box.createVerticalStrut(6));
        add(topo, BorderLayout.NORTH);

        resultado.setEditable(false);
        resultado.setLineWrap(true);
        resultado.setWrapStyleWord(true);
        resultado.setText("O resultado da triagem simulada aparece aqui.");
        resultado.getAccessibleContext().setAccessibleName("Resultado da triagem");
        add(new JScrollPane(resultado), BorderLayout.CENTER);
    }

    private void adicionar(JPanel painel, String rotulo, int tecla, JTextField campo) {
        JLabel l = new JLabel(rotulo);
        l.setLabelFor(campo);
        l.setDisplayedMnemonic(tecla);
        painel.add(l);
        painel.add(campo);
    }

    private Leitura lerCampos() {
        Integer fc = Validacao.inteiro("Frequência cardíaca", frequencia.getText(), 20, 250, "bpm");
        Integer spo2 = Validacao.inteiro("Saturação de O₂", saturacao.getText(), 50, 100, "%");
        Double temp = Validacao.decimal("Temperatura", temperatura.getText(), 30.0, 45.0, "°C");
        if (fc == null && spo2 == null && temp == null) {
            throw new IllegalArgumentException("Informe ao menos um sinal vital.");
        }
        return new Leitura(fc, spo2, temp);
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
                        leitura.temperatura()),
                r -> {
                    StringBuilder sb = new StringBuilder("Leitura registrada para ")
                            .append(paciente.nome()).append(" às ")
                            .append(Formatos.hora(Instant.now())).append(".\n\n");
                    if (r.alertas().isEmpty()) {
                        sb.append("Nenhum alerta gerado.");
                    } else {
                        sb.append(r.alertas().size()).append(" alerta(s) gerado(s):\n");
                        for (AlertaDto a : r.alertas()) {
                            sb.append("• [").append(a.severidade()).append("] ")
                              .append(a.justificativa()).append("  (regra ").append(a.regra()).append(")\n");
                        }
                        sb.append("\nTriagem simulada: não é diagnóstico.");
                    }
                    resultado.setText(sb.toString());
                    frequencia.setText("");
                    saturacao.setText("");
                    temperatura.setText("");
                    frequencia.requestFocusInWindow();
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
                            v.temperatura(), v.medidoEm()).alertas().size();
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
            Arquivos.mostrarResumo(this, "Importação de leituras", resumo, rejeitadas);
        }, e -> {
            resultado.setText("Não foi possível importar o arquivo.");
            Mensagens.erro(this, e.getMessage());
        }, importar, registrar);
    }
}
