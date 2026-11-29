package com.style_store.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.style_store.demo.security.JwtAuthenticationFilter;

/**
 * Dos cadenas de seguridad:
 *  1) /api/** y /auth/**  -> sin sesión, protegidas con JWT (Bearer token).
 *  2) el resto -> aplicación web con sesión, formulario de login y roles.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** ADMINISTRADOR entra al panel; VENDEDOR entra a ventas. */
    @Bean
    public AuthenticationSuccessHandler successHandler() {
        return (request, response, auth) -> {
            boolean admin = auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMINISTRADOR"));
            response.sendRedirect(request.getContextPath() + (admin ? "/admin/productos" : "/ventas"));
        };
    }

    // ---------- Cadena 1: API REST con JWT ----------
    @Bean
    @Order(1)
    public SecurityFilterChain apiFilterChain(HttpSecurity http, JwtAuthenticationFilter jwtFilter) throws Exception {
        http.securityMatcher("/api/**", "/auth/**")
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.POST, "/auth/login").permitAll()
                .requestMatchers("/api/usuarios/**").hasRole("ADMINISTRADOR")
                .requestMatchers(HttpMethod.GET, "/api/**").hasAnyRole("ADMINISTRADOR", "VENDEDOR")
                .anyRequest().hasRole("ADMINISTRADOR"))
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((req, res, e) -> {
                    res.setStatus(401);
                    res.setContentType("application/json;charset=UTF-8");
                    res.getWriter().write("{\"error\":\"Token ausente o inválido\"}");
                })
                .accessDeniedHandler((req, res, e) -> {
                    res.setStatus(403);
                    res.setContentType("application/json;charset=UTF-8");
                    res.getWriter().write("{\"error\":\"No tiene permisos para esta operación\"}");
                }));
        return http.build();
    }

    // ---------- Cadena 2: aplicación web (sesión + roles) ----------
    @Bean
    @Order(2)
    public SecurityFilterChain webFilterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                // Recursos públicos
                .requestMatchers("/", "/login", "/error", "/acceso-denegado",
                        "/css/**", "/img/**", "/js/**", "/favicon.ico").permitAll()
                // Catálogo público (solo lectura)
                .requestMatchers(HttpMethod.GET, "/productos", "/productos/*").permitAll()
                // Panel de administración: solo ADMINISTRADOR
                .requestMatchers("/admin/**").hasRole("ADMINISTRADOR")
                // Eliminar ventas: solo ADMINISTRADOR (va antes de la regla general de /ventas)
                .requestMatchers(HttpMethod.POST, "/ventas/*/eliminar").hasRole("ADMINISTRADOR")
                // Ventas: ambos roles
                .requestMatchers("/ventas/**").hasAnyRole("ADMINISTRADOR", "VENDEDOR")
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("correo")
                .passwordParameter("contrasena")
                .successHandler(successHandler())
                .failureUrl("/login?error")
                .permitAll())
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID"))
            .exceptionHandling(ex -> ex.accessDeniedPage("/acceso-denegado"));
        return http.build();
    }
}
