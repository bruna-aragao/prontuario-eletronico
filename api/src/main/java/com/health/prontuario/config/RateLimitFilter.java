package com.health.prontuario.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.health.prontuario.exception.ErroResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Filtro leve de limitação de requisições por IP para mitigar ataques de força bruta
 * no endpoint de autenticação (/me) e abuso no autocadastro público (/auth/registrar-paciente).
 */
@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final long JANELA_MS = 60_000L;
    private static final int LIMITE_ME = 120;
    private static final int LIMITE_LOGIN = 20;
    private static final int LIMITE_RECUPERACAO = 10;
    private static final int LIMITE_CADASTRO = 30;

    private final ConcurrentHashMap<String, Deque<Long>> historico = new ConcurrentHashMap<>();
    private final ObjectMapper mapper;

    public RateLimitFilter(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String uri = req.getRequestURI();
        int limite = limiteParaRota(uri, req.getMethod());
        if (limite > 0) {
            long agora = System.currentTimeMillis();
            if (historico.size() > 500) {
                historico.entrySet().removeIf(e -> {
                    synchronized (e.getValue()) {
                        while (!e.getValue().isEmpty() && agora - e.getValue().peekFirst() > JANELA_MS) {
                            e.getValue().pollFirst();
                        }
                        return e.getValue().isEmpty();
                    }
                });
            }
            String chave = extrairIpCliente(req) + "|" + uri;
            Deque<Long> timestamps = historico.computeIfAbsent(chave, k -> new ArrayDeque<>());
            synchronized (timestamps) {
                while (!timestamps.isEmpty() && agora - timestamps.peekFirst() > JANELA_MS) {
                    timestamps.pollFirst();
                }
                if (timestamps.size() >= limite) {
                    res.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                    res.setCharacterEncoding(StandardCharsets.UTF_8.name());
                    res.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    ErroResponse erro = new ErroResponse(429,
                            "Muitas requisições em sequência. Aguarde um minuto e tente novamente.",
                            List.of());
                    res.getWriter().write(mapper.writeValueAsString(erro));
                    return;
                }
                timestamps.addLast(agora);
            }
        }
        chain.doFilter(req, res);
    }

    private static String extrairIpCliente(HttpServletRequest req) {
        String realIp = req.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }
        String forwarded = req.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int virgula = forwarded.indexOf(',');
            return (virgula > 0 ? forwarded.substring(0, virgula) : forwarded).trim();
        }
        return req.getRemoteAddr();
    }

    private static int limiteParaRota(String uri, String metodo) {
        if ("POST".equalsIgnoreCase(metodo)) {
            if ("/auth/esqueci-senha".equals(uri) || "/auth/redefinir-senha".equals(uri)) {
                return LIMITE_RECUPERACAO;
            }
            if ("/auth/registrar-paciente".equals(uri)) {
                return LIMITE_CADASTRO;
            }
            if ("/auth/login".equals(uri)) {
                return LIMITE_LOGIN;
            }
        }
        if ("GET".equalsIgnoreCase(metodo) && "/me".equals(uri)) {
            return LIMITE_ME;
        }
        return 0;
    }
}
