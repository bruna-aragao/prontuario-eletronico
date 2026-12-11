package com.health.prontuario.service;

import com.health.prontuario.dto.RegistroRequest;
import com.health.prontuario.dto.RegistroResponse;
import com.health.prontuario.model.*;
import com.health.prontuario.exception.RecursoNaoEncontradoException;
import com.health.prontuario.files.ValidadorAnexo;
import com.health.prontuario.repository.AnexoExameRepository;
import com.health.prontuario.repository.RegistroClinicoRepository;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Serviço responsável pelos registros do prontuário médico (evoluções, receitas e exames).
 * Aplica criptografia AES-256 nas anotações restritas do médico e nos arquivos de exames,
 * garantindo que pacientes não visualizem notas internas da equipe.
 */
@Service
public class RegistroService {

    private final PacienteService pacienteService;
    private final RegistroClinicoRepository registros;
    private final AnexoExameRepository anexos;
    private final CryptoService cripto;
    private final NotificacaoService notificacoes;
    private final AuditoriaService auditoria;

    public RegistroService(PacienteService pacienteService, RegistroClinicoRepository registros,
                           AnexoExameRepository anexos, CryptoService cripto,
                           NotificacaoService notificacoes, AuditoriaService auditoria) {
        this.anexos = anexos;
        this.pacienteService = pacienteService;
        this.registros = registros;
        this.cripto = cripto;
        this.notificacoes = notificacoes;
        this.auditoria = auditoria;
    }

    /** Arquivo baixado: nome, tipo e conteúdo já decifrado. */
    public record ArquivoAnexo(String nome, String tipo, byte[] conteudo) { }

    /**
     * Cria o registro. Exame exige o arquivo (PDF, PNG ou JPG); os outros tipos não aceitam anexo.
     */
    @Transactional
    public RegistroResponse criar(Long pacienteId, RegistroRequest req, String responsavel,
                                  String nomeArquivo, byte[] conteudoArquivo) {
        Paciente p = pacienteService.buscar(pacienteId);
        boolean veioArquivo = conteudoArquivo != null && conteudoArquivo.length > 0
                || nomeArquivo != null && !nomeArquivo.isBlank();
        if (req.tipo() == TipoRegistro.EXAME && !veioArquivo) {
            throw new IllegalArgumentException("O exame precisa do arquivo anexo (PDF, PNG ou JPG).");
        }
        if (req.tipo() != TipoRegistro.EXAME && veioArquivo) {
            throw new IllegalArgumentException("Só exames aceitam arquivo anexo.");
        }
        ValidadorAnexo.Anexo anexo = req.tipo() == TipoRegistro.EXAME
                ? ValidadorAnexo.validar(nomeArquivo, conteudoArquivo) : null;
        String nota = (req.nota() == null || req.nota().isBlank()) ? null : cripto.cifrar(req.nota());

        RegistroClinico r = switch (req.tipo()) {
            case EXAME -> {
                if (req.unidade() == null || req.unidade().isBlank()) {
                    throw new IllegalArgumentException("Informe a unidade do resultado do exame");
                }
                yield new Exame(p, responsavel, nota, req.titulo(), req.detalhe(), req.unidade());
            }
            case RECEITA -> new Receita(p, responsavel, nota, req.titulo(), req.detalhe());
            case ATENDIMENTO -> new Atendimento(p, responsavel, nota, req.titulo(), req.detalhe());
        };
        RegistroClinico salvo = registros.save(r);
        if (anexo != null) {
            Exame exame = (Exame) salvo;
            exame.registrarAnexo(anexo.nome(), anexo.tipo(), anexo.conteudo().length);
            anexos.save(new AnexoExame(exame, cripto.cifrarBytes(anexo.conteudo())));
        }
        auditoria.registrar(responsavel, "NOVO_REGISTRO_" + req.tipo().name(),
                req.titulo() + " — Paciente #" + p.getId());
        if (p.getUsuario() != null) {
            String tituloNotif = switch (req.tipo()) {
                case RECEITA -> "Nova receita emitida";
                case EXAME -> "Novo resultado de exame disponível";
                case ATENDIMENTO -> "Novo atendimento registrado";
            };
            notificacoes.notificarUsuario(p.getUsuario(), tituloNotif,
                    req.titulo() + " — confira em seu histórico no Portal do Paciente.",
                    "CLINICO", "/paciente");
        }
        return RegistroResponse.de(salvo, req.nota());
    }

    /**
     * MEDICO: tudo, com notas decifradas. PACIENTE: apenas o próprio histórico,
     * somente exames e atendimentos, sem notas clínicas.
     */
    @Transactional(readOnly = true)
    public List<RegistroResponse> historico(Long pacienteId, boolean medico, String login) {
        Paciente p = pacienteService.buscar(pacienteId);
        if (!medico && !login.equals(p.getUsuario())) {
            throw new AccessDeniedException("Acesso restrito ao próprio histórico");
        }
        auditoria.registrar(login, "LEITURA_HISTORICO", "Leitura do prontuário #" + pacienteId);
        return registros.findByPacienteIdOrderByCriadoEmDesc(pacienteId).stream()
                .filter(r -> medico || r.isVisivelAoPaciente())
                .map(r -> RegistroResponse.de(r,
                        medico && r.getNotaCifrada() != null ? cripto.decifrar(r.getNotaCifrada()) : null))
                .toList();
    }

    /** Arquivo do exame. MEDICO vê qualquer um; PACIENTE só os do próprio prontuário. */
    @Transactional(readOnly = true)
    public ArquivoAnexo baixarAnexo(Long pacienteId, Long registroId, boolean medico, String login) {
        Paciente p = pacienteService.buscar(pacienteId);
        if (!medico && !login.equals(p.getUsuario())) {
            throw new AccessDeniedException("Acesso restrito ao próprio histórico");
        }
        RegistroClinico r = registros.findById(registroId)
                .filter(x -> x.getPaciente().getId().equals(pacienteId))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Registro " + registroId + " não encontrado"));
        if (!(r instanceof Exame exame) || exame.getAnexoNome() == null) {
            throw new RecursoNaoEncontradoException("Este registro não tem arquivo anexo");
        }
        AnexoExame a = anexos.findByExameId(registroId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Arquivo do exame não encontrado"));
        auditoria.registrar(login, "DOWNLOAD_EXAME",
                "Download de anexo do exame #" + registroId + " (Paciente #" + pacienteId + ")");
        return new ArquivoAnexo(exame.getAnexoNome(), exame.getAnexoTipo(), cripto.decifrarBytes(a.getConteudoCifrado()));
    }
}
