package com.health.prontuario.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Perfis: RECEPCAO (cadastra e faz triagem inicial), MEDICO (prontuário completo)
 * e PACIENTE (somente leitura do próprio histórico).
 * Usuários em memória são provisórios (MVP); depois podem vir do banco.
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
                .requestMatchers(HttpMethod.POST, "/pacientes").hasRole("RECEPCAO")
                .requestMatchers(HttpMethod.POST, "/pacientes/*/registros").hasRole("MEDICO")
                .requestMatchers(HttpMethod.GET, "/pacientes/*/historico").hasAnyRole("MEDICO", "PACIENTE")
                .requestMatchers(HttpMethod.POST, "/pacientes/*/sinais").hasAnyRole("RECEPCAO", "MEDICO")
                .requestMatchers(HttpMethod.GET, "/alertas").hasAnyRole("MEDICO", "RECEPCAO")
                .anyRequest().denyAll());
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService usuarios(PasswordEncoder enc, @Value("${app.usuarios.senha-dev}") String senha) {
        return new InMemoryUserDetailsManager(
                User.withUsername("recepcao").password(enc.encode(senha)).roles("RECEPCAO").build(),
                User.withUsername("medico").password(enc.encode(senha)).roles("MEDICO").build(),
                User.withUsername("paciente").password(enc.encode(senha)).roles("PACIENTE").build());
    }
}
