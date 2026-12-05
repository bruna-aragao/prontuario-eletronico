package com.health.prontuario.service;

import com.health.prontuario.model.TokenRecuperacaoSenha;
import com.health.prontuario.model.Usuario;
import com.health.prontuario.repository.TokenRecuperacaoSenhaRepository;
import com.health.prontuario.repository.UsuarioRepository;
import com.health.prontuario.util.ValidadorSenha;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class RecuperacaoSenhaService {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private TokenRecuperacaoSenhaRepository tokenRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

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

            // Aqui você integraria com um serviço de e-mail
            // emailService.enviarTokenRecuperacao(usuario.get().getEmail(), token);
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
