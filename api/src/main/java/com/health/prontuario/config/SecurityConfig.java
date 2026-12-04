package com.health.prontuario.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.health.prontuario.exception.ErroResponse;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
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

/**
 * Perfis e regras de acesso:
 * - RECEPCAO: cadastra pacientes, cria acesso de paciente e gerencia agenda; não vê prontuário, sinais nem alertas.
 * - MEDICO: prontuário completo (com notas decifradas e edição clínica de alergias), sinais, alertas e agenda.
 * - PACIENTE: leitura do próprio histórico (exames, atendimentos e receitas sem notas), próprios sinais,
 *   próprios agendamentos e edição do próprio perfil.
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filtros(HttpSecurity http, RateLimitFilter rateLimitFilter, ObjectMapper mapper)
            throws Exception {
        http.csrf(c -> c.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .httpBasic(Customizer.withDefaults())
            .headers(h -> h
                .contentTypeOptions(Customizer.withDefaults())
                .frameOptions(f -> f.deny())
                .cacheControl(Customizer.withDefaults()))
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((req, res, e) -> escreverErro(
                        res, mapper, HttpStatus.UNAUTHORIZED,
                        "Autenticação obrigatória. Informe usuário e senha válidos."))
                .accessDeniedHandler((req, res, e) -> escreverErro(
                        res, mapper, HttpStatus.FORBIDDEN,
                        "Acesso negado: seu perfil não tem permissão para esta operação.")))
            .addFilterBefore(rateLimitFilter, BasicAuthenticationFilter.class)
            .authorizeHttpRequests(a -> a
                .requestMatchers("/error").permitAll()
                .requestMatchers(HttpMethod.POST, "/auth/registrar-paciente").permitAll()
                .requestMatchers(HttpMethod.GET, "/me").authenticated()
                .requestMatchers(HttpMethod.PUT, "/me").authenticated()
                .requestMatchers(HttpMethod.PUT, "/me/senha").authenticated()
                .requestMatchers(HttpMethod.POST, "/usuarios").hasRole("RECEPCAO")
                .requestMatchers(HttpMethod.GET, "/pacientes").hasAnyRole("RECEPCAO", "MEDICO")
                .requestMatchers(HttpMethod.POST, "/pacientes").hasRole("RECEPCAO")
                .requestMatchers(HttpMethod.GET, "/pacientes/*").hasAnyRole("RECEPCAO", "MEDICO", "PACIENTE")
                .requestMatchers(HttpMethod.PUT, "/pacientes/*/dados-clinicos").hasRole("MEDICO")
                .requestMatchers(HttpMethod.POST, "/pacientes/*/registros").hasRole("MEDICO")
                .requestMatchers(HttpMethod.GET, "/pacientes/*/historico").hasAnyRole("MEDICO", "PACIENTE")
                .requestMatchers(HttpMethod.GET, "/pacientes/*/registros/*/anexo").hasAnyRole("MEDICO", "PACIENTE")
                .requestMatchers(HttpMethod.POST, "/pacientes/*/sinais").hasRole("MEDICO")
                .requestMatchers(HttpMethod.GET, "/pacientes/*/sinais").hasAnyRole("MEDICO", "PACIENTE")
                .requestMatchers(HttpMethod.GET, "/alertas").hasRole("MEDICO")
                .requestMatchers(HttpMethod.GET, "/agendamentos").hasAnyRole("RECEPCAO", "MEDICO", "PACIENTE")
                .requestMatchers(HttpMethod.POST, "/agendamentos").hasAnyRole("RECEPCAO", "MEDICO", "PACIENTE")
                .requestMatchers(HttpMethod.PATCH, "/agendamentos/*/cancelar").hasAnyRole("RECEPCAO", "MEDICO", "PACIENTE")
                .requestMatchers("/agendamentos", "/agendamentos/**").hasAnyRole("RECEPCAO", "MEDICO")
                .anyRequest().denyAll());
        return http.build();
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
