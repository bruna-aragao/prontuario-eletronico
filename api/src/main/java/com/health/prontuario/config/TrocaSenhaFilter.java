package com.health.prontuario.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.health.prontuario.exception.ErroResponse;
import com.health.prontuario.repository.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Garante que contas criadas com troca obrigatória no 1º login só acessem /me, /me/senha e /auth/**
 * até definirem sua nova senha pessoal.
 */
@Component
public class TrocaSenhaFilter extends OncePerRequestFilter {

    private final UsuarioRepository usuarios;
    private final ObjectMapper mapper;

    public TrocaSenhaFilter(UsuarioRepository usuarios, ObjectMapper mapper) {
        this.usuarios = usuarios;
        this.mapper = mapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !rotaLiberada(req)) {
            boolean precisa = usuarios.findByLogin(auth.getName())
                    .map(u -> u.isPrecisaTrocarSenha())
                    .orElse(false);
            if (precisa) {
                res.setStatus(HttpStatus.FORBIDDEN.value());
                res.setCharacterEncoding(StandardCharsets.UTF_8.name());
                res.setContentType(MediaType.APPLICATION_JSON_VALUE);
                res.getWriter().write(mapper.writeValueAsString(new ErroResponse(
                        HttpStatus.FORBIDDEN.value(),
                        "Troca de senha obrigatória no primeiro acesso. Defina uma nova senha antes de continuar.",
                        List.of())));
                return;
            }
        }
        chain.doFilter(req, res);
    }

    private static boolean rotaLiberada(HttpServletRequest req) {
        String uri = req.getRequestURI();
        String metodo = req.getMethod();
        return ("GET".equalsIgnoreCase(metodo) && "/me".equals(uri))
                || ("PUT".equalsIgnoreCase(metodo) && "/me/senha".equals(uri))
                || ("POST".equalsIgnoreCase(metodo) && "/me/aceitar-lgpd".equals(uri))
                || uri.startsWith("/auth/")
                || "/error".equals(uri);
    }
}
