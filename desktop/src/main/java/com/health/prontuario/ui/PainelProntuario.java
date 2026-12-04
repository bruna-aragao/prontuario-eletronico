package com.health.prontuario.ui;

import com.health.prontuario.client.ApiClient;
import com.health.prontuario.client.PacienteDto;
import com.health.prontuario.client.RegistroDto;
import com.health.prontuario.files.ArquivoAnexo;
import com.health.prontuario.files.ArquivoInvalidoException;
import com.health.prontuario.util.Validacao;
import java.io.File;
import java.util.ArrayList;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.ListDataEvent;
import javax.swing.event.ListDataListener;
import javax.swing.table.DefaultTableModel;

/**
 * Histórico do paciente.
 * Médico: escolhe o paciente, vê exames, receitas, atendimentos e notas (decifradas pela API)
 * e cria novos registros. Paciente: vê só o próprio histórico, sem notas e sem formulário.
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

    private final JComboBox<TipoRegistro> tipo = new JComboBox<>(TIPOS);
    private final JLabel rotuloTitulo = new JLabel();
    private final JLabel rotuloDetalhe = new JLabel();
    private final JTextField titulo = new JTextField(24);
    private final JTextField detalhe = new JTextField(24);
    private final JLabel rotuloUnidade = new JLabel("Unidade *");
    private final JTextField unidade = new JTextField(8);
    private final JTextArea nota = new JTextArea(3, 24);
    private final JButton salvar = new BotaoPrimario("Salvar registro");
    private final JLabel rotuloArquivo = new JLabel("Arquivo do exame *");
    private final JTextField arquivoEscolhido = new JTextField(24);
    private final JButton escolherArquivo = new JButton("Escolher arquivo...");
    private final JButton baixarAnexo = new JButton("Baixar arquivo do exame...");
    private File anexo;
    private final List<RegistroDto> exibidos = new ArrayList<>();

    private int sequencia = 0;           // descarta respostas antigas se o usuário trocar de paciente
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
        super(new BorderLayout(8, 8));
        this.api = api;
        this.modelo = modelo;
        this.medico = medico;
        this.pacienteFixo = pacienteFixo;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        tabela = medico
                ? Tabelas.somenteLeitura("Data", "Tipo", "Título", "Detalhe", "Unidade", "Responsável", "Arquivo", "Nota clínica")
                : Tabelas.somenteLeitura("Data", "Tipo", "Título", "Detalhe", "Unidade", "Responsável", "Arquivo");
        tabela.getAccessibleContext().setAccessibleName("Histórico do paciente");

        JPanel topo = new JPanel(new BorderLayout());
        if (medico) {
            topo.add(new SeletorPaciente(api, modelo), BorderLayout.WEST);
        } else {
            topo.add(new JLabel("Seu histórico de exames e atendimentos"), BorderLayout.WEST);
        }
        JButton atualizar = new JButton("Atualizar histórico");
        atualizar.setMnemonic(KeyEvent.VK_H);
        atualizar.addActionListener(e -> carregar(true));
        baixarAnexo.setMnemonic(KeyEvent.VK_B);
        baixarAnexo.setToolTipText("Selecione um exame na tabela");
        baixarAnexo.addActionListener(e -> baixar());
        JPanel botoesTopo = new JPanel();
        botoesTopo.add(baixarAnexo);
        botoesTopo.add(atualizar);
        topo.add(botoesTopo, BorderLayout.EAST);
        add(topo, BorderLayout.NORTH);

        JPanel centro = new JPanel(new BorderLayout(4, 4));
        centro.add(new JScrollPane(tabela), BorderLayout.CENTER);
        centro.add(status, BorderLayout.SOUTH);
        add(centro, BorderLayout.CENTER);

        if (medico) {
            add(criarFormulario(), BorderLayout.SOUTH);
            modelo.addListDataListener(new ListDataListener() {
                @Override public void contentsChanged(ListDataEvent e) {
                    SwingUtilities.invokeLater(() -> carregar(false));
                }
                @Override public void intervalAdded(ListDataEvent e) { }
                @Override public void intervalRemoved(ListDataEvent e) { }
            });
        }
    }

    @Override
    public void addNotify() {
        super.addNotify();
        carregar(true);
    }

    // ------------------------------------------------------------ formulário (médico)

    private JPanel criarFormulario() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createTitledBorder("Novo registro no prontuário"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 6, 3, 6);
        c.anchor = GridBagConstraints.WEST;

        JLabel rotuloTipo = new JLabel("Tipo");
        rotuloTipo.setLabelFor(tipo);
        rotuloTipo.setDisplayedMnemonic(KeyEvent.VK_T);
        tipo.addActionListener(e -> ajustarRotulos());
        rotuloTitulo.setLabelFor(titulo);
        rotuloDetalhe.setLabelFor(detalhe);
        rotuloUnidade.setLabelFor(unidade);

        JLabel rotuloNota = new JLabel("Nota clínica (cifrada no banco)");
        rotuloNota.setLabelFor(nota);
        rotuloNota.setDisplayedMnemonic(KeyEvent.VK_N);
        nota.setLineWrap(true);
        nota.setWrapStyleWord(true);

        c.gridx = 0; c.gridy = 0; p.add(rotuloTipo, c);
        c.gridx = 1; p.add(tipo, c);
        c.gridx = 2; p.add(rotuloUnidade, c);
        c.gridx = 3; p.add(unidade, c);
        c.gridx = 0; c.gridy = 1; p.add(rotuloTitulo, c);
        c.gridx = 1; c.gridwidth = 3; c.fill = GridBagConstraints.HORIZONTAL; p.add(titulo, c);
        c.gridx = 0; c.gridy = 2; c.gridwidth = 1; c.fill = GridBagConstraints.NONE; p.add(rotuloDetalhe, c);
        c.gridx = 1; c.gridwidth = 3; c.fill = GridBagConstraints.HORIZONTAL; p.add(detalhe, c);
        c.gridx = 0; c.gridy = 3; c.gridwidth = 1; c.fill = GridBagConstraints.NONE; p.add(rotuloArquivo, c);
        arquivoEscolhido.setEditable(false);
        rotuloArquivo.setLabelFor(escolherArquivo);
        escolherArquivo.setMnemonic(KeyEvent.VK_E);
        escolherArquivo.addActionListener(e -> escolher());
        c.gridx = 1; c.gridwidth = 2; c.fill = GridBagConstraints.HORIZONTAL; p.add(arquivoEscolhido, c);
        c.gridx = 3; c.gridwidth = 1; c.fill = GridBagConstraints.NONE; p.add(escolherArquivo, c);
        c.gridx = 0; c.gridy = 4; c.gridwidth = 1; c.fill = GridBagConstraints.NONE; p.add(rotuloNota, c);
        c.gridx = 1; c.gridwidth = 3; c.fill = GridBagConstraints.HORIZONTAL;
        p.add(new JScrollPane(nota), c);
        c.gridx = 1; c.gridy = 5; c.gridwidth = 1; c.fill = GridBagConstraints.NONE;
        salvar.setMnemonic(KeyEvent.VK_S);
        salvar.addActionListener(e -> salvar());
        p.add(salvar, c);

        ajustarRotulos();
        return p;
    }

    private void ajustarRotulos() {
        TipoRegistro t = (TipoRegistro) tipo.getSelectedItem();
        rotuloTitulo.setText(t.rotuloTitulo());
        rotuloDetalhe.setText(t.rotuloDetalhe());
        rotuloUnidade.setVisible(t.usaUnidade());
        unidade.setVisible(t.usaUnidade());
        if (!t.usaUnidade()) {
            unidade.setText("");
        }
        boolean exame = t.usaUnidade();          // só exames levam arquivo
        rotuloArquivo.setVisible(exame);
        arquivoEscolhido.setVisible(exame);
        escolherArquivo.setVisible(exame);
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

    /** Baixa o arquivo do exame selecionado na tabela. */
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
                ArquivoAnexo.validar(anexo);   // o arquivo pode ter mudado desde que foi escolhido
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

    // ------------------------------------------------------------ histórico

    private void carregar(boolean forcar) {
        Long id;
        if (medico) {
            PacienteDto p = modelo.selecionado();
            id = p == null ? null : p.id();
        } else {
            id = pacienteFixo;
        }
        if (id == null) {
            Tabelas.modelo(tabela).setRowCount(0);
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
        Tarefas.executar(() -> api.historico(idFinal), lista -> {
            if (minha == sequencia) {
                mostrar(lista);
            }
        }, e -> {
            if (minha == sequencia) {
                status.setText("Falha ao carregar o histórico: " + e.getMessage());
            }
        });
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
        status.setText(lista.isEmpty() ? "Nenhum registro no histórico." : lista.size() + " registro(s).");
    }
}
