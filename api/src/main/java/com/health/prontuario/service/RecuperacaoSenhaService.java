package com.health.prontuario.service;

import com.health.prontuario.model.TokenRecuperacaoSenha;
import com.health.prontuario.model.Usuario;
import com.health.prontuario.repository.TokenRecuperacaoSenhaRepository;
import com.health.prontuario.repository.UsuarioRepository;
import com.health.prontuario.util.ValidadorSenha;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Slf4j
public class RecuperacaoSenhaService {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private TokenRecuperacaoSenhaRepository tokenRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private MailService mailService;

    private static final int MINUTOS_VALIDADE_TOKEN = 60;

    @Transactional
    public void criarTokenRecuperacao(String login) {
        var usuario = usuarioRepository.findByLogin(Usuario.normalizar(login));
        if (usuario.isPresent()) {
            var existingToken = tokenRepository.findByUsuarioAndUtilizadoFalse(usuario.get());
            existingToken.ifPresent(tokenRepository::delete);

            String token = UUID.randomUUID().toString();
            TokenRecuperacaoSenha novoToken = new TokenRecuperacaoSenha(
                    usuario.get(),
                    token,
                    MINUTOS_VALIDADE_TOKEN
            );
            tokenRepository.save(novoToken);

            // Enviar token por e-mail
            String linkRecuperacao = "http://localhost:8080/api/usuarios/resetar-senha?token=" + token;
            try {
                mailService.enviarEmailRecuperacaoSenha(
                        usuario.get().getEmail(),
                        usuario.get().getNomeExibicao(),
                        linkRecuperacao
                );
            } catch (Exception e) {
                log.warn("Erro ao enviar email de recuperação para {}: {}", usuario.get().getEmail(), e.getMessage());
                // Token foi criado mesmo com erro no email, usuario pode recuperar manualmente
            }
        }
    }

    @Transactional
    public void resetarSenha(String token, String novaSenha) {
        ValidadorSenha.validar(novaSenha);

        TokenRecuperacaoSenha tokenRec = tokenRepository.findByToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Token inválido ou expirado"));

        if (!tokenRec.isValido()) {
            throw new IllegalArgumentException("Token expirado");
        }

        Usuario usuario = tokenRec.getUsuario();
        String novoHash = passwordEncoder.encode(novaSenha);
        usuario.trocarSenhaHash(novoHash);

        usuarioRepository.save(usuario);
        tokenRec.marcarComoUtilizado();
        tokenRepository.save(tokenRec);
    }
}
