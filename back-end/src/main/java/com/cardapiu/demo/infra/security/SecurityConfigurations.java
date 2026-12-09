package com.cardapiu.demo.infra.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfigurations {

    @Autowired
    SecurityFilter securityFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) throws Exception {
        return httpSecurity
                .csrf(csrf -> csrf.disable())
                .cors(cors -> {})
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.POST, "/auth/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/auth/register").permitAll()

                        // --- Regras de Acesso para Restaurantes ---
                        .requestMatchers(HttpMethod.GET, "/restaurantes", "/restaurantes/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/restaurantes").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/restaurantes/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/restaurantes/**").hasRole("ADMIN")

                        .requestMatchers(HttpMethod.PATCH, "/pedidos/*/status").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/pedidos/restaurante/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/pedidos/meus-pedidos/**").hasRole("USER")

                        .requestMatchers(HttpMethod.GET, "/produtos", "/produtos/**").hasAnyRole("ADMIN", "USER")
                        .requestMatchers("/produtos", "/produtos/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/categorias", "/categorias/**").authenticated()
                        .requestMatchers("/categorias", "/categorias/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/entregadores").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/pedidos").hasAnyRole("ADMIN", "USER")

                        .requestMatchers("/cardapio/**").hasAnyRole("ADMIN", "USER")

                        .requestMatchers("/entregadores/**").hasAnyRole("ADMIN", "DELIVERER")
                        .requestMatchers("/entregas/**").hasAnyRole("ADMIN", "DELIVERER")

                        .anyRequest().authenticated()
                )
                .addFilterBefore(securityFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
