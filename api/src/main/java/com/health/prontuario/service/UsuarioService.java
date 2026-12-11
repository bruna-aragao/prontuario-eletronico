package com.health.prontuario.service;

import com.health.prontuario.dto.AdminUsuarioRequest;
import com.health.prontuario.dto.AutocadastroPacienteRequest;
import com.health.prontuario.dto.MeResponse;
import com.health.prontuario.dto.MedicoResumoResponse;
import com.health.prontuario.dto.PerfilUpdateRequest;
import com.health.prontuario.dto.UsuarioAdminResponse;
import com.health.prontuario.dto.UsuarioRequest;
import com.health.prontuario.dto.UsuarioResponse;
import com.health.prontuario.exception.PortalAcessoException;
import com.health.prontuario.exception.RecursoNaoEncontradoException;
import com.health.prontuario.model.Paciente;
import com.health.prontuario.model.PerfilUsuario;
import com.health.prontuario.model.TokenRecuperacao;
import com.health.prontuario.model.Usuario;
import com.health.prontuario.repository.PacienteRepository;
import com.health.prontuario.repository.TokenRecuperacaoRepository;
import com.health.prontuario.repository.UsuarioRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {

    private static final Logger log = LoggerFactory.getLogger(UsuarioService.class);
    private static final String ALFABETO_TOKEN = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UsuarioRepository usuarios;
    private final PacienteRepository pacientes;
    private final TokenRecuperacaoRepository tokens;
    private final PasswordEncoder encoder;
    private final NotificacaoService notificacoes;
    private final AuditoriaService auditoria;
    private final boolean exporCodigoDev;

    public UsuarioService(UsuarioRepository usuarios, PacienteRepository pacientes,
                          TokenRecuperacaoRepository tokens, PasswordEncoder encoder,
                          NotificacaoService notificacoes, AuditoriaService auditoria,
                          @Value("${app.auth.expor-codigo-dev:false}") boolean exporCodigoDev) {
        this.usuarios = usuarios;
        this.pacientes = pacientes;
        this.tokens = tokens;
        this.encoder = encoder;
        this.notificacoes = notificacoes;
        this.auditoria = auditoria;
        this.exporCodigoDev = exporCodigoDev;
    }

    /** Recepção/Admin cria conta do paciente já cadastrado, exigindo troca no 1º login. */
    @Transactional
    public UsuarioResponse criarAcessoPaciente(UsuarioRequest req) {
        String login = Usuario.normalizar(req.login());
        Paciente p = pacientes.findById(req.pacienteId()).orElseThrow(
                () -> new RecursoNaoEncontradoException("Paciente " + req.pacienteId() + " não encontrado"));
        ValidadorSenha.validarForte(login, req.senha());
        if (usuarios.existsByLogin(login)) {
            throw new IllegalArgumentException("Este login já está em uso. Escolha outro.");
        }
        if (p.getUsuario() == null) {
            if (pacientes.existsByUsuario(login)) {
                throw new IllegalArgumentException("Este login já está ligado a outro paciente. Escolha outro.");
            }
        } else if (!p.getUsuario().equals(login)) {
            throw new IllegalArgumentException("Este paciente já está ligado ao login \"" + p.getUsuario() + "\". Use esse login.");
        }
        Usuario u = new Usuario(login, encoder.encode(req.senha()), PerfilUsuario.PACIENTE);
        u.atualizarDadosPerfil(p.getNome(), p.getEmail(), p.getTelefone(), null);
        u.definirPrecisaTrocarSenha(true);
        u = usuarios.save(u);
        p.vincularUsuario(u.getLogin());
        pacientes.save(p);
        auditoria.registrar("recepcao", "CRIACAO_ACESSO_PACIENTE", "Acesso criado para " + login);
        notificacoes.notificarUsuario(login, "Bem-vindo ao Portal do Paciente",
                "Seu acesso foi criado. Por segurança, defina uma nova senha pessoal.", "CONTA", "/trocar-senha");
        return UsuarioResponse.de(u, p.getId());
    }

    /** Autocadastro público exclusivo para o perfil PACIENTE. */
    @Transactional
    public UsuarioResponse autocadastrarPaciente(AutocadastroPacienteRequest req) {
        String login = Usuario.normalizar(req.login());
        ValidadorSenha.validarForte(login, req.senha());
        if (usuarios.existsByLogin(login) || pacientes.existsByUsuario(login)) {
            throw new IllegalArgumentException("Este login já está em uso. Escolha outro.");
        }
        Paciente p = new Paciente(req.nome(), req.dataNascimento(), login);
        p.atualizarDadosPessoais(req.nome(), req.email(), req.telefone(), null, null);
        p = pacientes.save(p);

        Usuario u = new Usuario(login, encoder.encode(req.senha()), PerfilUsuario.PACIENTE);
        u.atualizarDadosPerfil(req.nome(), req.email(), req.telefone(), null);
        u = usuarios.save(u);
        auditoria.registrar(login, "AUTOCADASTRO", "Paciente autocadastrado com prontuário #" + p.getId());
        return UsuarioResponse.de(u, p.getId());
    }

    /** Cria contas iniciais sem aplicar validação de complexidade para compatibilidade de ambiente inicial. */
    @Transactional
    public Usuario criarContaInterna(String login, String senha, PerfilUsuario perfil) {
        return usuarios.save(new Usuario(login, encoder.encode(senha), perfil));
    }

    @Transactional
    public Usuario criarContaInterna(String login, String senha, PerfilUsuario perfil,
                                     String nomeExibicao, String crm, String especialidade) {
        Usuario u = new Usuario(login, encoder.encode(senha), perfil);
        u.atualizarDadosPerfil(nomeExibicao, null, null, crm);
        u.definirEspecialidade(especialidade);
        return usuarios.save(u);
    }

    /** Autenticação padrão sem restrição de portal (mantida para compatibilidade de testes legados). */
    @Transactional(readOnly = true)
    public MeResponse autenticar(String login, String senha) {
        return autenticar(login, senha, null);
    }

    /**
     * Valida login, situação ativa da conta e senha com BCrypt.
     * Após validar as credenciais, verifica se a conta pertence ao portal escolhido (Paciente ou Funcionário).
     */
    @Transactional(readOnly = true)
    public MeResponse autenticar(String login, String senha, String tipoAcesso) {
        String norm = Usuario.normalizar(login);
        Usuario u = usuarios.findByLogin(norm)
                .orElseThrow(() -> new BadCredentialsException("Usuário ou senha inválidos."));
        if (!u.isAtivo()) {
            throw new DisabledException("Esta conta está desativada. Procure o administrador.");
        }
        if (!encoder.matches(senha, u.getSenhaHash())) {
            throw new BadCredentialsException("Usuário ou senha inválidos.");
        }
        validarPortalAcesso(u.getPerfil(), tipoAcesso);
        Paciente p = u.getPerfil() == PerfilUsuario.PACIENTE
                ? pacientes.findByUsuario(u.getLogin()).orElse(null)
                : null;
        return montarMeResponse(u, p);
    }

    /**
     * Impede que uma conta de funcionário entre pela aba de paciente e vice-versa,
     * exibindo uma orientação clara sobre qual botão selecionar.
     */
    private static void validarPortalAcesso(PerfilUsuario perfilReal, String tipoAcesso) {
        if (tipoAcesso == null || tipoAcesso.isBlank()) {
            return;
        }
        String portal = tipoAcesso.trim().toUpperCase(java.util.Locale.ROOT);
        if ("PACIENTE".equals(portal) && perfilReal != PerfilUsuario.PACIENTE) {
            throw new PortalAcessoException(
                    "Este é um acesso de funcionário (médico, recepção ou administração). Para acessar, clique no botão \"Funcionário\".");
        }
        if ("FUNCIONARIO".equals(portal) && perfilReal == PerfilUsuario.PACIENTE) {
            throw new PortalAcessoException(
                    "Este acesso é exclusivo para pacientes. Para entrar no seu portal, clique no botão \"Paciente\".");
        }
    }

    @Transactional(readOnly = true)
    public MeResponse perfilDe(String login) {
        Usuario u = usuarios.findByLogin(Usuario.normalizar(login))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
        Paciente p = u.getPerfil() == PerfilUsuario.PACIENTE
                ? pacientes.findByUsuario(u.getLogin()).orElse(null)
                : null;
        return montarMeResponse(u, p);
    }

    @Transactional
    public MeResponse atualizarPerfil(String login, PerfilUpdateRequest req) {
        Usuario u = usuarios.findByLogin(Usuario.normalizar(login))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
        String reg = (u.getPerfil() == PerfilUsuario.MEDICO || u.getPerfil() == PerfilUsuario.ADMIN)
                ? req.registroProfissional() : null;
        u.atualizarDadosPerfil(req.nomeExibicao(), req.email(), req.telefone(), reg);
        usuarios.save(u);

        Paciente p = u.getPerfil() == PerfilUsuario.PACIENTE
                ? pacientes.findByUsuario(u.getLogin()).orElse(null)
                : null;
        if (p != null) {
            p.atualizarDadosPessoais(req.nomeExibicao(), req.email(), req.telefone(),
                    req.contatoEmergencia(), req.endereco());
            pacientes.save(p);
        }
        auditoria.registrar(u.getLogin(), "ATUALIZACAO_PERFIL", "Dados pessoais atualizados pelo próprio usuário");
        return montarMeResponse(u, p);
    }

    @Transactional
    public void alterarSenha(String login, String senhaAtual, String novaSenha) {
        Usuario u = usuarios.findByLogin(Usuario.normalizar(login))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
        if (!encoder.matches(senhaAtual, u.getSenhaHash())) {
            throw new IllegalArgumentException("A senha atual está incorreta.");
        }
        if (encoder.matches(novaSenha, u.getSenhaHash())) {
            throw new IllegalArgumentException("A nova senha deve ser diferente da atual.");
        }
        ValidadorSenha.validarForte(u.getLogin(), novaSenha);
        u.trocarSenhaHash(encoder.encode(novaSenha));
        u.definirPrecisaTrocarSenha(false);
        usuarios.save(u);
        auditoria.registrar(u.getLogin(), "ALTERACAO_SENHA", "Senha alterada pelo usuário");
    }

    @Transactional
    public void solicitarRecuperacao(String loginInformado, String emailOuCpf) {
        String login = Usuario.normalizar(loginInformado);
        var opt = usuarios.findByLogin(login);
        if (opt.isEmpty() || !opt.get().isAtivo()) {
            return;
        }
        Usuario u = opt.get();
        Paciente p = u.getPerfil() == PerfilUsuario.PACIENTE
                ? pacientes.findByUsuario(u.getLogin()).orElse(null) : null;
        String conf = emailOuCpf == null ? "" : emailOuCpf.trim().toLowerCase(java.util.Locale.ROOT);
        boolean confere = confereDado(u.getEmail(), conf)
                || confereDado(u.getCpf(), conf)
                || (p != null && (confereDado(p.getEmail(), conf) || confereDado(p.getCpf(), conf)));
        if (!confere) {
            return;
        }
        String codigo = gerarCodigoSeguro();
        tokens.save(new TokenRecuperacao(login, sha256(codigo), Instant.now().plus(15, ChronoUnit.MINUTES)));
        if (exporCodigoDev) {
            log.info("Código de recuperação emitido para {}: {}", login, codigo);
            notificacoes.notificarPerfil(PerfilUsuario.ADMIN,
                    "Solicitação de recuperação de senha",
                    "Usuário '" + login + "' solicitou redefinição. Código de autorização gerado: " + codigo,
                    "SEGURANCA", "/admin");
        } else {
            log.info("Token de recuperação emitido para usuário {}", login);
            notificacoes.notificarPerfil(PerfilUsuario.ADMIN,
                    "Solicitação de recuperação de senha",
                    "Usuário '" + login + "' solicitou redefinição de senha.",
                    "SEGURANCA", "/admin");
        }
        auditoria.registrar(login, "SOLICITACAO_RECUPERACAO_SENHA", "Token temporário gerado (15 min)");
    }

    @Transactional
    public void redefinirSenhaComToken(String loginInformado, String codigo, String novaSenha) {
        String login = Usuario.normalizar(loginInformado);
        TokenRecuperacao token = tokens.findTopByLoginAndUsadoFalseOrderByIdDesc(login)
                .orElseThrow(() -> new IllegalArgumentException("Código de verificação inválido ou expirado."));
        if (!token.valido(sha256(codigo == null ? "" : codigo.trim().toUpperCase(java.util.Locale.ROOT)), Instant.now())) {
            throw new IllegalArgumentException("Código de verificação inválido ou expirado.");
        }
        Usuario u = usuarios.findByLogin(login)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
        ValidadorSenha.validarForte(login, novaSenha);
        u.trocarSenhaHash(encoder.encode(novaSenha));
        u.definirPrecisaTrocarSenha(false);
        usuarios.save(u);
        token.marcarUsado();
        tokens.save(token);
        auditoria.registrar(login, "REDEFINICAO_SENHA_TOKEN", "Senha redefinida via código de verificação");
    }

    @Transactional(readOnly = true)
    public List<MedicoResumoResponse> listarMedicosAtivos() {
        return usuarios.findByPerfilAndAtivoTrueOrderByNomeExibicaoAsc(PerfilUsuario.MEDICO)
                .stream().map(MedicoResumoResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public List<UsuarioAdminResponse> listarTodosAdmin() {
        return usuarios.findAllByOrderByLoginAsc().stream()
                .map(u -> UsuarioAdminResponse.de(u,
                        u.getPerfil() == PerfilUsuario.PACIENTE
                                ? pacientes.findByUsuario(u.getLogin()).map(Paciente::getId).orElse(null)
                                : null))
                .toList();
    }

    @Transactional
    public UsuarioAdminResponse criarUsuarioAdmin(AdminUsuarioRequest req, String adminLogin) {
        String login = Usuario.normalizar(req.login());
        ValidadorSenha.validarForte(login, req.senha());
        if (usuarios.existsByLogin(login)) {
            throw new IllegalArgumentException("Este login já está em uso. Escolha outro.");
        }
        Usuario u = new Usuario(login, encoder.encode(req.senha()), req.perfil());
        u.atualizarDadosPerfil(
                (req.nomeExibicao() == null || req.nomeExibicao().isBlank()) ? login : req.nomeExibicao(),
                req.email(), req.telefone(), req.registroProfissional());
        u.definirEspecialidade(req.especialidade());
        u.definirCpf(req.cpf());
        u.definirPrecisaTrocarSenha(true);
        u = usuarios.save(u);

        Long pacId = null;
        if (req.perfil() == PerfilUsuario.PACIENTE && req.pacienteId() != null) {
            Paciente p = pacientes.findById(req.pacienteId()).orElseThrow(
                    () -> new RecursoNaoEncontradoException("Paciente " + req.pacienteId() + " não encontrado"));
            p.vincularUsuario(login);
            pacientes.save(p);
            pacId = p.getId();
        }
        auditoria.registrar(adminLogin, "ADMIN_CRIOU_USUARIO",
                "Criado usuário " + login + " (" + req.perfil().name() + ")");
        return UsuarioAdminResponse.de(u, pacId);
    }

    @Transactional
    public UsuarioAdminResponse alterarAtivoAdmin(Long id, boolean ativo, String adminLogin) {
        Usuario u = usuarios.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
        if (u.getLogin().equals(Usuario.normalizar(adminLogin)) && !ativo) {
            throw new IllegalArgumentException("Você não pode desativar o próprio usuário administrador.");
        }
        u.definirAtivo(ativo);
        usuarios.save(u);
        auditoria.registrar(adminLogin, "ADMIN_STATUS_USUARIO",
                "Usuário " + u.getLogin() + (ativo ? " ativado" : " desativado"));
        Long pacId = u.getPerfil() == PerfilUsuario.PACIENTE
                ? pacientes.findByUsuario(u.getLogin()).map(Paciente::getId).orElse(null) : null;
        return UsuarioAdminResponse.de(u, pacId);
    }

    @Transactional
    public String resetarSenhaAdmin(Long id, String adminLogin) {
        Usuario u = usuarios.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
        String temp = "Saude@" + (1000 + RANDOM.nextInt(9000)) + "a";
        u.trocarSenhaHash(encoder.encode(temp));
        u.definirPrecisaTrocarSenha(true);
        usuarios.save(u);
        auditoria.registrar(adminLogin, "ADMIN_RESET_SENHA", "Senha resetada para usuário " + u.getLogin());
        notificacoes.notificarUsuario(u.getLogin(), "Senha redefinida pelo administrador",
                "Use a senha temporária fornecida pela equipe e altere no próximo acesso.", "SEGURANCA", "/trocar-senha");
        return temp;
    }

    private static boolean confereDado(String salvo, String informado) {
        if (salvo == null || salvo.isBlank() || informado.isBlank()) {
            return false;
        }
        String a = salvo.replaceAll("[.\\-\\s]", "").toLowerCase(java.util.Locale.ROOT);
        String b = informado.replaceAll("[.\\-\\s]", "").toLowerCase(java.util.Locale.ROOT);
        return a.equals(b) || salvo.trim().equalsIgnoreCase(informado);
    }

    private static String gerarCodigoSeguro() {
        StringBuilder sb = new StringBuilder(8);
        for (int i = 0; i < 8; i++) {
            sb.append(ALFABETO_TOKEN.charAt(RANDOM.nextInt(ALFABETO_TOKEN.length())));
        }
        return sb.toString();
    }

    private static String sha256(String valor) {
        try {
            byte[] dig = MessageDigest.getInstance("SHA-256").digest(valor.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(dig);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Registra o aceite formal do Termo de Uso e Política de Privacidade (LGPD)
     * no primeiro acesso do paciente e grava o evento na trilha de auditoria.
     */
    @Transactional
    public MeResponse aceitarTermoLgpd(String login) {
        Usuario u = usuarios.findByLogin(Usuario.normalizar(login))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
        if (!u.isTermoLgpdAceito()) {
            u.registrarAceiteLgpd(Instant.now());
            usuarios.save(u);
            auditoria.registrar(u.getLogin(), "ACEITE_TERMO_LGPD",
                    "Titular registrou aceite do Termo de Uso e Política de Privacidade (LGPD)");
        }
        Paciente p = u.getPerfil() == PerfilUsuario.PACIENTE
                ? pacientes.findByUsuario(u.getLogin()).orElse(null)
                : null;
        return montarMeResponse(u, p);
    }

    private static MeResponse montarMeResponse(Usuario u, Paciente p) {
        return new MeResponse(
                u.getLogin(),
                u.getPerfil().name(),
                p != null ? p.getId() : null,
                p != null ? p.getNome() : u.getNomeExibicao(),
                u.getEmail() != null ? u.getEmail() : (p != null ? p.getEmail() : null),
                u.getTelefone() != null ? u.getTelefone() : (p != null ? p.getTelefone() : null),
                u.getRegistroProfissional(),
                u.getEspecialidade(),
                u.isPrecisaTrocarSenha(),
                p != null ? p.getTipoSanguineo() : null,
                p != null ? p.getAlergias() : null,
                p != null ? p.getComorbidades() : null,
                p != null ? p.getContatoEmergencia() : null,
                p != null ? p.getEndereco() : null,
                u.isTermoLgpdAceito(),
                u.getTermoLgpdAceitoEm());
    }
}
