package com.health.prontuario.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class MailService {

    private final JavaMailSender mailSender;

    public void enviarEmailRecuperacaoSenha(String email, String nomeUsuario, String linkRecuperacao) {
        try {
            SimpleMailMessage mensagem = new SimpleMailMessage();
            mensagem.setTo(email);
            mensagem.setSubject("Recuperação de Senha - Prontuário Eletrônico");
            mensagem.setText(construirCorpoEmail(nomeUsuario, linkRecuperacao));
            mensagem.setFrom("noreply@prontuario.com");
            
            mailSender.send(mensagem);
            log.info("Email de recuperação de senha enviado para: {}", email);
        } catch (Exception e) {
            log.error("Erro ao enviar email para recuperação de senha: {}", email, e);
            throw new RuntimeException("Erro ao enviar email de recuperação", e);
        }
    }

    private String construirCorpoEmail(String nomeUsuario, String linkRecuperacao) {
        return "Olá " + nomeUsuario + ",\n\n" +
                "Recebemos uma solicitação para recuperar sua senha no Prontuário Eletrônico.\n\n" +
                "Para redefinir sua senha, clique no link abaixo:\n" +
                linkRecuperacao + "\n\n" +
                "Este link é válido por 1 hora.\n\n" +
                "Se você não solicitou essa recuperação, ignore este email.\n\n" +
                "Atenciosamente,\n" +
                "Sistema Prontuário Eletrônico";
    }
}
