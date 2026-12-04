package com.health.prontuario.ui;

import com.health.prontuario.client.ApiClient;
import com.health.prontuario.client.PacienteDto;
import com.health.prontuario.client.RegistroDto;
import com.health.prontuario.files.ArquivoAnexo;
import com.health.prontuario.files.ArquivoInvalidoException;
import com.health.prontuario.files.ExportadorHistorico;
import com.health.prontuario.files.ExportadorPdf;
import com.health.prontuario.util.Validacao;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.ListDataEvent;
import javax.swing.event.ListDataListener;
import javax.swing.table.DefaultTableModel;

/**
 * Histórico clínico completo do paciente com barra de ferramentas em 2 linhas,
 * banner de alergias com quebra limpa, JSplitPane entre histórico e lançamento, e grade de 2 colunas.
 */
public class PainelProntuario extends JPanel {

    private record TipoRegistro(String codigo, String rotulo, String rotuloTitulo,
                                String rotuloDetalhe, boolean usaUnidade) {
        @Override
        public String toString() {
            return rotulo;
        }
    }

    private static final TipoRegistro[] TIPOS = {
        new TipoRegistro("EXAME", "Exame", "Nome do exame *", "Resultado *", true),
        new TipoRegistro("RECEITA", "Receita", "Medicamento *", "Posologia *", false),
        new TipoRegistro("ATENDIMENTO", "Atendimento", "Motivo *", "Resumo *", false),
    };

    private final ApiClient api;
    private final ModeloPacientes modelo;
    private final boolean medico;
    private final Long pacienteFixo;
    private final JTable tabela;
    private final JLabel status = new JLabel(" ");

    private final JComboBox<String> filtroTipo = new JComboBox<>(new String[] {"Todos", "EXAME", "RECEITA", "ATENDIMENTO"});
    private final PainelCard cardAlergias = new PainelCard(new BorderLayout(12, 0), 10, 16, Tema.CARD, Tema.BORDA);
    private final JLabel faixaAlergias = new JLabel("Tipo sanguíneo e alergias: carregando...");
    private final JButton editarAlergias = new BotaoSecundario("Editar alergias / tipo");

    private final JComboBox<TipoRegistro> tipo = new JComboBox<>(TIPOS);
    private final JLabel rotuloTitulo = new JLabel("Nome do exame *");
    private final JLabel rotuloDetalhe = new JLabel("Resultado *");
    private final JTextField titulo = new JTextField(22);
    private final JTextField detalhe = new JTextField(22);
    private final JTextField unidade = new JTextField(10);
    private final JPanel slotUnidade;
    private final JTextArea nota = new JTextArea(3, 24);
    private final JButton salvar = new BotaoPrimario("Salvar registro");
    private final JTextField arquivoEscolhido = new JTextField(22);
    private final JButton escolherArquivo = new BotaoSecundario("Escolher arquivo...");
    private final JPanel slotArquivo;
    private final JButton baixarAnexo = new BotaoSecundario("Baixar anexo...");
    private final JButton exportarCsv = new BotaoSecundario("Exportar CSV");
    private final JButton exportarPdf = new BotaoSecundario("Gerar PDF");
    private File anexo;
    private final List<RegistroDto> todosRegistros = new ArrayList<>();
    private final List<RegistroDto> exibidos = new ArrayList<>();

    private int sequencia = 0;
    private Long carregadoId = null;

    /** Visão do médico. */
    public PainelProntuario(ApiClient api, ModeloPacientes modelo) {
        this(api, modelo, true, null);
    }

    /** Visão do paciente, fixa no próprio prontuário. */
    public PainelProntuario(ApiClient api, long pacienteId) {
        this(api, null, false, pacienteId);
    }

    private PainelProntuario(ApiClient api, ModeloPacientes modelo, boolean medico, Long pacienteFixo) {
        super(new BorderLayout(10, 10));
        this.api = api;
        this.modelo = modelo;
        this.medico = medico;
        this.pacienteFixo = pacienteFixo;
        setBackground(Tema.FUNDO);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        Tema.estilizarCampos(titulo, detalhe, unidade, arquivoEscolhido, nota);
        Tema.placeholder(titulo, "Ex.: Hemograma completo ou Dipirona 500mg");
        Tema.placeholder(detalhe, "Ex.: Resultado, posologia ou resumo clínico");
        Tema.placeholder(unidade, "Ex.: mg/dL, UI/L");
        Tema.placeholder(arquivoEscolhido, "Selecione PDF, PNG ou JPG (até 5 MB)");

        this.slotUnidade = Tema.campoComRotulo("Unidade *", 0, unidade);
        JPanel linhaArq = new JPanel(new BorderLayout(8, 0));
        linhaArq.setOpaque(false);
        arquivoEscolhido.setEditable(false);
        escolherArquivo.setMnemonic(KeyEvent.VK_E);
        escolherArquivo.addActionListener(e -> escolher());
        linhaArq.add(arquivoEscolhido, BorderLayout.CENTER);
        linhaArq.add(escolherArquivo, BorderLayout.EAST);
        this.slotArquivo = Tema.campoComRotulo("Arquivo do exame * (PDF, PNG ou JPG)", KeyEvent.VK_E, linhaArq);

        tabela = medico
                ? Tabelas.somenteLeitura("Data", "Tipo", "Título", "Detalhe", "Unidade", "Responsável", "Arquivo", "Nota clínica")
                : Tabelas.somenteLeitura("Data", "Tipo", "Título", "Detalhe", "Unidade", "Responsável", "Arquivo");
        tabela.getAccessibleContext().setAccessibleName("Histórico do paciente");
        configurarLargurasTabela();

        JPanel topoGeral = new JPanel();
        topoGeral.setOpaque(false);
        topoGeral.setLayout(new BoxLayout(topoGeral, BoxLayout.Y_AXIS));

        JPanel topo = new PainelCard(new GridBagLayout(), 10, 16);
        topo.setAlignmentX(LEFT_ALIGNMENT);
        GridBagConstraints ct = new GridBagConstraints();
        ct.insets = new Insets(2, 0, 4, 0);
        ct.fill = GridBagConstraints.HORIZONTAL;
        ct.weightx = 1.0;
        ct.gridx = 0; ct.gridy = 0;
        if (medico) {
            topo.add(new SeletorPaciente(api, modelo), ct);
        } else {
            JLabel tituloPaciente = new JLabel("Meu Histórico Clínico, Exames e Receitas");
            tituloPaciente.setFont(Tema.escolherFonte(Font.BOLD, 16));
            tituloPaciente.setForeground(Tema.PRIMARIA_ESCURA);
            topo.add(tituloPaciente, ct);
        }

        JButton atualizar = new BotaoSecundario("Atualizar histórico");
        atualizar.setMnemonic(KeyEvent.VK_H);
        atualizar.addActionListener(e -> carregar(true));
        baixarAnexo.setMnemonic(KeyEvent.VK_B);
        baixarAnexo.setToolTipText("Selecione um exame na tabela");
        baixarAnexo.addActionListener(e -> baixar());
        exportarCsv.addActionListener(e -> exportarHistorico());
        exportarPdf.setToolTipText("Gera PDF do registro selecionado ou do histórico completo");
        exportarPdf.addActionListener(e -> exportarPdf());
        filtroTipo.addActionListener(e -> aplicarFiltro());

        JPanel linhaAcoes = new JPanel(new BorderLayout(8, 0));
        linhaAcoes.setOpaque(false);
        JPanel esqFiltro = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        esqFiltro.setOpaque(false);
        JLabel lblFiltro = new JLabel("Filtrar por tipo:");
        lblFiltro.setFont(Tema.escolherFonte(Font.BOLD, 12));
        esqFiltro.add(lblFiltro);
        esqFiltro.add(filtroTipo);

        JPanel dirAcoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        dirAcoes.setOpaque(false);
        dirAcoes.add(baixarAnexo);
        dirAcoes.add(exportarPdf);
        dirAcoes.add(exportarCsv);
        dirAcoes.add(atualizar);

        linhaAcoes.add(esqFiltro, BorderLayout.WEST);
        linhaAcoes.add(dirAcoes, BorderLayout.EAST);
        ct.gridy = 1; ct.insets = new Insets(4, 0, 0, 0);
        topo.add(linhaAcoes, ct);
        topoGeral.add(topo);
        topoGeral.add(Box.createVerticalStrut(8));

        cardAlergias.setAlignmentX(LEFT_ALIGNMENT);
        faixaAlergias.setFont(Tema.escolherFonte(Font.BOLD, 13));
        faixaAlergias.setForeground(Tema.TEXTO_SUAVE);
        cardAlergias.add(faixaAlergias, BorderLayout.CENTER);
        if (medico) {
            editarAlergias.addActionListener(e -> editarDadosClinicos());
            cardAlergias.add(editarAlergias, BorderLayout.EAST);
        }
        topoGeral.add(cardAlergias);
        add(topoGeral, BorderLayout.NORTH);

        JPanel centro = new PainelCard(new BorderLayout(8, 8), 12, 14);
        JScrollPane scrollTabela = new JScrollPane(tabela);
        scrollTabela.setBorder(BorderFactory.createLineBorder(Tema.BORDA));
        scrollTabela.setMinimumSize(new Dimension(0, 160));
        centro.add(scrollTabela, BorderLayout.CENTER);
        status.setFont(Tema.escolherFonte(Font.PLAIN, 12));
        status.setForeground(Tema.TEXTO_SUAVE);
        centro.add(status, BorderLayout.SOUTH);

        if (medico) {
            JScrollPane formScroll = Tema.scrollLimpo(criarFormulario());
            formScroll.setMinimumSize(new Dimension(0, 210));
            JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, centro, formScroll);
            split.setResizeWeight(0.54);
            split.setBorder(BorderFactory.createEmptyBorder());
            split.setOpaque(false);
            split.setDividerSize(8);
            add(split, BorderLayout.CENTER);

            modelo.addListDataListener(new ListDataListener() {
                @Override public void contentsChanged(ListDataEvent e) {
                    SwingUtilities.invokeLater(() -> carregar(false));
                }
                @Override public void intervalAdded(ListDataEvent e) { }
                @Override public void intervalRemoved(ListDataEvent e) { }
            });
        } else {
            add(centro, BorderLayout.CENTER);
        }
    }

    private void configurarLargurasTabela() {
        int[] larguras = medico
                ? new int[] {135, 110, 160, 180, 75, 110, 120, 190}
                : new int[] {140, 110, 180, 220, 80, 120, 140};
        for (int i = 0; i < larguras.length && i < tabela.getColumnModel().getColumnCount(); i++) {
            tabela.getColumnModel().getColumn(i).setPreferredWidth(larguras[i]);
        }
        tabela.getColumnModel().getColumn(1).setCellRenderer(new Tabelas.PillRenderer(tipoReg -> switch (tipoReg) {
            case "EXAME" -> new java.awt.Color[] {new java.awt.Color(0xE0F2FE), new java.awt.Color(0x0369A1)};
            case "RECEITA" -> new java.awt.Color[] {Tema.LIMA, Tema.PRIMARIA_ESCURA};
            default -> new java.awt.Color[] {new java.awt.Color(0xEEF2FF), new java.awt.Color(0x3730A3)};
        }));
    }

    @Override
    public void addNotify() {
        super.addNotify();
        carregar(true);
    }

    private JPanel criarFormulario() {
        JPanel p = new PainelCard(new GridBagLayout(), 14, 18);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        c.anchor = GridBagConstraints.NORTHWEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        JLabel cab = new JLabel("Novo registro no prontuário");
        cab.setFont(Tema.escolherFonte(Font.BOLD, 15));
        cab.setForeground(Tema.PRIMARIA_ESCURA);
        c.gridx = 0; c.gridy = 0; c.gridwidth = 2; c.weightx = 1.0;
        p.add(cab, c);

        tipo.addActionListener(e -> ajustarRotulos());
        c.gridwidth = 1; c.gridy = 1;
        c.gridx = 0; c.weightx = 0.55;
        p.add(Tema.campoComRotulo("Tipo de registro", KeyEvent.VK_T, tipo), c);
        c.gridx = 1; c.weightx = 0.45;
        p.add(slotUnidade, c);

        c.gridy = 2;
        c.gridx = 0; c.weightx = 0.5;
        p.add(enveloparRotuloDinamico(rotuloTitulo, titulo), c);
        c.gridx = 1; c.weightx = 0.5;
        p.add(enveloparRotuloDinamico(rotuloDetalhe, detalhe), c);

        c.gridy = 3; c.gridx = 0; c.gridwidth = 2; c.weightx = 1.0;
        p.add(slotArquivo, c);

        nota.setLineWrap(true);
        nota.setWrapStyleWord(true);
        JScrollPane scrollNota = new JScrollPane(nota);
        scrollNota.setBorder(BorderFactory.createLineBorder(Tema.BORDA));
        c.gridy = 4; c.weighty = 1.0; c.fill = GridBagConstraints.BOTH;
        p.add(Tema.campoComRotulo("Nota clínica (criptografada no banco — visível apenas para médicos)",
                KeyEvent.VK_N, scrollNota), c);

        salvar.setMnemonic(KeyEvent.VK_S);
        salvar.addActionListener(e -> salvar());
        JPanel barraSalvar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        barraSalvar.setOpaque(false);
        barraSalvar.add(salvar);
        c.gridy = 5; c.weighty = 0; c.fill = GridBagConstraints.HORIZONTAL; c.insets = new Insets(8, 6, 0, 6);
        p.add(barraSalvar, c);

        ajustarRotulos();
        return p;
    }

    private static JPanel enveloparRotuloDinamico(JLabel lbl, JTextField campo) {
        JPanel box = new JPanel(new BorderLayout(0, 4));
        box.setOpaque(false);
        lbl.setFont(Tema.escolherFonte(Font.BOLD, 12));
        lbl.setForeground(Tema.TEXTO);
        lbl.setLabelFor(campo);
        box.add(lbl, BorderLayout.NORTH);
        box.add(campo, BorderLayout.CENTER);
        return box;
    }

    private void ajustarRotulos() {
        TipoRegistro t = (TipoRegistro) tipo.getSelectedItem();
        rotuloTitulo.setText(t.rotuloTitulo());
        rotuloDetalhe.setText(t.rotuloDetalhe());
        slotUnidade.setVisible(t.usaUnidade());
        if (!t.usaUnidade()) {
            unidade.setText("");
        }
        boolean exame = t.usaUnidade();
        slotArquivo.setVisible(exame);
        if (!exame) {
            limparArquivo();
        }
    }

    private void escolher() {
        File f = Arquivos.escolherAnexo(this);
        if (f == null) {
            return;
        }
        try {
            anexo = ArquivoAnexo.validar(f);
            arquivoEscolhido.setText(f.getName());
        } catch (ArquivoInvalidoException e) {
            Mensagens.erro(this, e.getMessage());
        }
    }

    private void limparArquivo() {
        anexo = null;
        arquivoEscolhido.setText("");
    }

    private void editarDadosClinicos() {
        PacienteDto paciente = modelo.selecionado();
        if (paciente == null) {
            Mensagens.erro(this, "Selecione um paciente primeiro.");
            return;
        }
        JDialog d = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Dados Clínicos de " + paciente.nome(), JDialog.ModalityType.APPLICATION_MODAL);
        JTextField cTipo = new JTextField(paciente.tipoSanguineo() == null ? "" : paciente.tipoSanguineo(), 10);
        JTextField cAlergias = new JTextField(paciente.alergias() == null ? "" : paciente.alergias(), 26);
        JTextField cComorb = new JTextField(paciente.comorbidades() == null ? "" : paciente.comorbidades(), 26);
        Tema.estilizarCampos(cTipo, cAlergias, cComorb);
        Tema.placeholder(cTipo, "Ex.: O+, AB-");
        Tema.placeholder(cAlergias, "Ex.: Dipirona, Penicilina, Amendoim");
        Tema.placeholder(cComorb, "Ex.: Hipertensão, Diabetes tipo 2");

        JPanel card = new PainelCard(new GridBagLayout(), 18, 22);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 6, 5, 6);
        g.anchor = GridBagConstraints.NORTHWEST;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1.0;

        g.gridx = 0; g.gridy = 0; card.add(Tema.campoComRotulo("Tipo sanguíneo", 0, cTipo), g);
        g.gridy = 1; card.add(Tema.campoComRotulo("Alergias registradas", 0, cAlergias), g);
        g.gridy = 2; card.add(Tema.campoComRotulo("Comorbidades / Condições crônicas", 0, cComorb), g);

        JButton salvarBtn = new BotaoPrimario("Salvar dados clínicos");
        JButton cancelarBtn = new BotaoSecundario("Cancelar");
        cancelarBtn.addActionListener(e -> d.dispose());
        salvarBtn.addActionListener(e -> Tarefas.executar(
                () -> api.atualizarDadosClinicos(paciente.id(), cTipo.getText(), cAlergias.getText(), cComorb.getText()),
                atualizado -> {
                    d.dispose();
                    atualizarBannerAlergias(atualizado);
                    Tarefas.executar(api::listarPacientes, lista -> {
                        modelo.definir(lista);
                        modelo.selecionarPorId(atualizado.id());
                    }, ex -> { });
                },
                ex -> Mensagens.erro(d, ex.getMessage()),
                salvarBtn));

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.setOpaque(false);
        botoes.add(cancelarBtn);
        botoes.add(salvarBtn);
        g.gridy = 3; g.insets = new Insets(12, 6, 2, 6);
        card.add(botoes, g);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(Tema.FUNDO);
        wrap.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        wrap.add(card, BorderLayout.CENTER);
        d.setContentPane(wrap);
        d.getRootPane().setDefaultButton(salvarBtn);
        d.pack();
        d.setMinimumSize(new Dimension(460, 320));
        d.setLocationRelativeTo(this);
        d.setVisible(true);
    }

    private void atualizarBannerAlergias(PacienteDto p) {
        if (p == null) {
            cardAlergias.definirCores(Tema.CARD, Tema.BORDA);
            faixaAlergias.setText("<html>Selecione um paciente para visualizar tipo sanguíneo e alergias.</html>");
            faixaAlergias.setForeground(Tema.TEXTO_SUAVE);
            return;
        }
        String ts = (p.tipoSanguineo() == null || p.tipoSanguineo().isBlank()) ? "Não informado" : p.tipoSanguineo();
        boolean temAlergia = p.alergias() != null && !p.alergias().isBlank();
        String al = temAlergia ? p.alergias() : "Nenhuma informada";
        String co = (p.comorbidades() == null || p.comorbidades().isBlank()) ? "Nenhuma" : p.comorbidades();
        if (temAlergia) {
            cardAlergias.definirCores(Tema.ALERTA_FUNDO, Tema.ALERTA_BORDA);
            faixaAlergias.setForeground(Tema.ERRO);
        } else {
            cardAlergias.definirCores(Tema.PRIMARIA_CLARA, Tema.PRIMARIA);
            faixaAlergias.setForeground(Tema.PRIMARIA_ESCURA);
        }
        faixaAlergias.setText("<html><b>Tipo Sanguíneo:</b> " + ts + " &nbsp;•&nbsp; <b>Alergias:</b> " + al
                + " &nbsp;•&nbsp; <b>Comorbidades:</b> " + co + "</html>");
    }

    private void exportarHistorico() {
        File destino = Arquivos.escolherParaSalvar(this, "Exportar histórico clínico (CSV)", "historico_prontuario.csv");
        if (destino == null) {
            return;
        }
        List<RegistroDto> copia = new ArrayList<>(exibidos);
        Tarefas.executar(() -> ExportadorHistorico.exportar(copia, medico, destino),
                n -> Mensagens.info(this, n + " registro(s) exportado(s) para " + destino.getName() + "."),
                e -> Mensagens.erro(this, e.getMessage()), exportarCsv);
    }

    private void exportarPdf() {
        int linha = tabela.getSelectedRow();
        List<RegistroDto> alvo = linha >= 0
                ? List.of(exibidos.get(tabela.convertRowIndexToModel(linha)))
                : new ArrayList<>(exibidos);
        if (alvo.isEmpty()) {
            Mensagens.erro(this, "Não há registros clínicos carregados para gerar o PDF.");
            return;
        }
        String nomePac = (medico && modelo.selecionado() != null)
                ? modelo.selecionado().nome()
                : "Paciente #" + (pacienteFixo != null ? pacienteFixo : "");
        File destino = Arquivos.escolherParaSalvarPdf(this, "Gerar documento clínico (PDF)", "prontuario_documento.pdf");
        if (destino == null) {
            return;
        }
        Tarefas.executar(() -> ExportadorPdf.exportar(nomePac, alvo, medico, destino),
                n -> Mensagens.info(this, "Documento PDF gerado com " + n + " registro(s) em " + destino.getName() + "."),
                e -> Mensagens.erro(this, e.getMessage()), exportarPdf);
    }

    private void baixar() {
        int linha = tabela.getSelectedRow();
        if (linha < 0) {
            Mensagens.erro(this, "Selecione na tabela o exame cujo arquivo você quer baixar.");
            return;
        }
        RegistroDto r = exibidos.get(tabela.convertRowIndexToModel(linha));
        Long paciente = medico ? (modelo.selecionado() == null ? null : modelo.selecionado().id()) : pacienteFixo;
        if (r.anexoNome() == null || paciente == null) {
            Mensagens.erro(this, "Este registro não tem arquivo anexo. Só exames têm arquivo.");
            return;
        }
        File destino = Arquivos.escolherDestinoAnexo(this, r.anexoNome());
        if (destino == null) {
            return;
        }
        long idPaciente = paciente;
        status.setText("Baixando " + r.anexoNome() + "...");
        Tarefas.executar(() -> {
            byte[] bytes = api.baixarAnexo(idPaciente, r.id()).conteudo();
            try {
                java.nio.file.Files.write(destino.toPath(), bytes);
            } catch (java.io.IOException e) {
                throw new ArquivoInvalidoException("Não foi possível gravar em \"" + destino.getName()
                        + "\". Verifique a pasta escolhida e as permissões.");
            }
            return destino;
        }, f -> status.setText("Arquivo salvo em " + f.getAbsolutePath()),
           e -> { status.setText(" "); Mensagens.erro(this, e.getMessage()); }, baixarAnexo);
    }

    private void salvar() {
        PacienteDto paciente = modelo.selecionado();
        if (paciente == null) {
            Mensagens.erro(this, "Selecione um paciente antes de salvar o registro.");
            return;
        }
        TipoRegistro t = (TipoRegistro) tipo.getSelectedItem();
        String tit;
        String det;
        String uni = null;
        try {
            tit = Validacao.obrigatorio(t.rotuloTitulo().replace(" *", ""), titulo.getText());
            det = Validacao.obrigatorio(t.rotuloDetalhe().replace(" *", ""), detalhe.getText());
            if (t.usaUnidade()) {
                uni = Validacao.obrigatorio("Unidade", unidade.getText());
                if (anexo == null) {
                    throw new IllegalArgumentException(
                            "O arquivo do exame é obrigatório. Clique em \"Escolher arquivo...\" e selecione o PDF, PNG ou JPG.");
                }
                ArquivoAnexo.validar(anexo);
            }
        } catch (IllegalArgumentException | ArquivoInvalidoException e) {
            Mensagens.erro(this, e.getMessage());
            return;
        }
        String unidadeFinal = uni;
        String notaTexto = nota.getText();
        File arquivoFinal = anexo;
        Tarefas.executar(
                () -> t.usaUnidade()
                        ? api.criarExame(paciente.id(), tit, det, unidadeFinal, notaTexto, arquivoFinal)
                        : api.criarRegistro(paciente.id(), t.codigo(), tit, det, unidadeFinal, notaTexto),
                r -> {
                    titulo.setText("");
                    detalhe.setText("");
                    unidade.setText("");
                    nota.setText("");
                    limparArquivo();
                    titulo.requestFocusInWindow();
                    status.setText("Registro salvo no prontuário de " + paciente.nome() + ".");
                    carregar(true);
                },
                e -> Mensagens.erro(this, e.getMessage()),
                salvar);
    }

    private void carregar(boolean forcar) {
        Long id;
        if (medico) {
            PacienteDto p = modelo.selecionado();
            id = p == null ? null : p.id();
            atualizarBannerAlergias(p);
        } else {
            id = pacienteFixo;
        }
        if (id == null) {
            Tabelas.modelo(tabela).setRowCount(0);
            todosRegistros.clear();
            exibidos.clear();
            carregadoId = null;
            status.setText(medico ? "Selecione um paciente para ver o histórico." : " ");
            return;
        }
        if (!forcar && id.equals(carregadoId)) {
            return;
        }
        carregadoId = id;
        int minha = ++sequencia;
        status.setText("Carregando histórico...");
        long idFinal = id;
        if (!medico) {
            Tarefas.executar(() -> api.buscarPaciente(idFinal), this::atualizarBannerAlergias, ex -> { });
        }
        Tarefas.executar(() -> api.historico(idFinal), lista -> {
            if (minha == sequencia) {
                todosRegistros.clear();
                todosRegistros.addAll(lista);
                aplicarFiltro();
            }
        }, e -> {
            if (minha == sequencia) {
                status.setText("Falha ao carregar o histórico: " + e.getMessage());
            }
        });
    }

    private void aplicarFiltro() {
        String selecionado = String.valueOf(filtroTipo.getSelectedItem());
        List<RegistroDto> filtrados = "Todos".equals(selecionado)
                ? todosRegistros
                : todosRegistros.stream().filter(r -> selecionado.equalsIgnoreCase(r.tipo())).toList();
        mostrar(filtrados);
    }

    private void mostrar(List<RegistroDto> lista) {
        DefaultTableModel m = Tabelas.modelo(tabela);
        m.setRowCount(0);
        exibidos.clear();
        exibidos.addAll(lista);
        for (RegistroDto r : lista) {
            Object[] base = {Formatos.dataHora(r.criadoEm()), r.tipo(), r.titulo(), r.detalhe(),
                    Formatos.vazioSeNulo(r.unidade()), r.responsavel(), Formatos.vazioSeNulo(r.anexoNome())};
            if (medico) {
                Object[] linha = java.util.Arrays.copyOf(base, 8);
                linha[7] = Formatos.vazioSeNulo(r.nota());
                m.addRow(linha);
            } else {
                m.addRow(base);
            }
        }
        status.setText(lista.isEmpty() ? "Nenhum registro encontrado." : lista.size() + " registro(s).");
    }
}
