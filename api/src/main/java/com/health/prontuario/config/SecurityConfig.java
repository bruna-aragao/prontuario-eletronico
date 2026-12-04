package com.health.prontuario.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Perfis: RECEPCAO (cadastra pacientes e cuida da agenda; não vê prontuário, sinais nem alertas), MEDICO (prontuário completo, sinais, alertas e agenda)
 * e PACIENTE (somente leitura do próprio histórico).
 * As contas ficam na tabela usuarios (senha com hash BCrypt) e são lidas por UsuarioDetailsService.
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filtros(HttpSecurity http) throws Exception {
        http.csrf(c -> c.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .httpBasic(Customizer.withDefaults())
            .authorizeHttpRequests(a -> a
                .requestMatchers("/error").permitAll()
                .requestMatchers(HttpMethod.GET, "/me").authenticated()
                .requestMatchers(HttpMethod.PUT, "/me/senha").authenticated()
                .requestMatchers(HttpMethod.POST, "/usuarios").hasRole("RECEPCAO")
                .requestMatchers(HttpMethod.GET, "/pacientes").hasAnyRole("RECEPCAO", "MEDICO")
                .requestMatchers(HttpMethod.POST, "/pacientes").hasRole("RECEPCAO")
                .requestMatchers(HttpMethod.POST, "/pacientes/*/registros").hasRole("MEDICO")
                .requestMatchers(HttpMethod.GET, "/pacientes/*/historico").hasAnyRole("MEDICO", "PACIENTE")
                .requestMatchers(HttpMethod.GET, "/pacientes/*/registros/*/anexo").hasAnyRole("MEDICO", "PACIENTE")
                .requestMatchers(HttpMethod.POST, "/pacientes/*/sinais").hasRole("MEDICO")
                .requestMatchers(HttpMethod.GET, "/alertas").hasRole("MEDICO")
                .requestMatchers("/agendamentos", "/agendamentos/**").hasAnyRole("RECEPCAO", "MEDICO")
                .anyRequest().denyAll());
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
