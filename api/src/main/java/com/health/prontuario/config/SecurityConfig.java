package com.health.prontuario.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.health.prontuario.exception.ErroResponse;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Perfis e regras de acesso (JWT + HTTP Basic Stateless):
 * - ADMIN: acesso completo de administração, gestão de usuários, auditoria LGPD e visão de todos os módulos.
 * - RECEPCAO: pacientes (padrão SUS), vínculo/criação de acesso, pré-triagem/fila com chamada e agenda.
 * - MEDICO: prontuário, fila/consultas do próprio perfil médico, prescrições, exames cifrados, sinais e alertas.
 * - PACIENTE: leitura do próprio histórico sem notas médicas, sinais, agenda própria, notificações e perfil.
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filtros(HttpSecurity http, RateLimitFilter rateLimitFilter,
                                JwtAuthFilter jwtAuthFilter, TrocaSenhaFilter trocaSenhaFilter,
                                ObjectMapper mapper) throws Exception {
        http.csrf(c -> c.disable())
            .cors(Customizer.withDefaults())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .httpBasic(Customizer.withDefaults())
            .headers(h -> h
                .contentTypeOptions(Customizer.withDefaults())
                .frameOptions(f -> f.deny())
                .referrerPolicy(r -> r.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER))
                .cacheControl(Customizer.withDefaults()))
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((req, res, e) -> escreverErro(
                        res, mapper, HttpStatus.UNAUTHORIZED,
                        "Autenticação obrigatória. Informe usuário e senha válidos."))
                .accessDeniedHandler((req, res, e) -> escreverErro(
                        res, mapper, HttpStatus.FORBIDDEN,
                        "Acesso negado: seu perfil não tem permissão para esta operação.")))
            .addFilterBefore(rateLimitFilter, BasicAuthenticationFilter.class)
            .addFilterBefore(jwtAuthFilter, BasicAuthenticationFilter.class)
            .addFilterAfter(trocaSenhaFilter, BasicAuthenticationFilter.class)
            .authorizeHttpRequests(a -> a
                .requestMatchers("/error").permitAll()
                .requestMatchers(HttpMethod.POST, "/auth/login", "/auth/registrar-paciente",
                        "/auth/esqueci-senha", "/auth/redefinir-senha").permitAll()
                .requestMatchers(HttpMethod.GET, "/me").authenticated()
                .requestMatchers(HttpMethod.PUT, "/me").authenticated()
                .requestMatchers(HttpMethod.PUT, "/me/senha").authenticated()
                .requestMatchers(HttpMethod.POST, "/me/aceitar-lgpd").authenticated()
                .requestMatchers(HttpMethod.GET, "/medicos").authenticated()
                .requestMatchers("/notificacoes", "/notificacoes/**").authenticated()
                .requestMatchers(HttpMethod.POST, "/usuarios").hasAnyRole("RECEPCAO", "ADMIN")
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/dashboard/resumo").hasAnyRole("ADMIN", "RECEPCAO", "MEDICO")
                .requestMatchers(HttpMethod.GET, "/pacientes").hasAnyRole("RECEPCAO", "MEDICO", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/pacientes").hasAnyRole("RECEPCAO", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/pacientes/*").hasAnyRole("RECEPCAO", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/pacientes/*").hasAnyRole("RECEPCAO", "MEDICO", "PACIENTE", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/pacientes/*/dados-clinicos").hasAnyRole("MEDICO", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/pacientes/*/registros").hasAnyRole("MEDICO", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/pacientes/*/historico").hasAnyRole("MEDICO", "PACIENTE", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/pacientes/*/registros/*/anexo").hasAnyRole("MEDICO", "PACIENTE", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/pacientes/*/sinais").hasAnyRole("MEDICO", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/pacientes/*/sinais").hasAnyRole("MEDICO", "PACIENTE", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/alertas").hasAnyRole("MEDICO", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/triagens/painel").hasAnyRole("RECEPCAO", "MEDICO", "ADMIN")
                .requestMatchers("/triagens", "/triagens/**").hasAnyRole("RECEPCAO", "MEDICO", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/agendamentos").hasAnyRole("RECEPCAO", "MEDICO", "PACIENTE", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/agendamentos").hasAnyRole("RECEPCAO", "MEDICO", "PACIENTE", "ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/agendamentos/*/cancelar").hasAnyRole("RECEPCAO", "MEDICO", "PACIENTE", "ADMIN")
                .requestMatchers("/agendamentos", "/agendamentos/**").hasAnyRole("RECEPCAO", "MEDICO", "ADMIN")
                .anyRequest().denyAll());
        return http.build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.origins:http://localhost:5173,http://localhost:3000,http://localhost}") String origins) {
        CorsConfiguration cfg = new CorsConfiguration();
        cfg.setAllowedOrigins(Arrays.stream(origins.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList());
        cfg.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cfg.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "Origin"));
        cfg.setExposedHeaders(List.of("Content-Disposition"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cfg);
        return source;
    }

    private static void escreverErro(HttpServletResponse res, ObjectMapper mapper,
                                     HttpStatus status, String mensagem) throws IOException {
        res.setStatus(status.value());
        res.setCharacterEncoding(StandardCharsets.UTF_8.name());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.getWriter().write(mapper.writeValueAsString(new ErroResponse(status.value(), mensagem, List.of())));
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
