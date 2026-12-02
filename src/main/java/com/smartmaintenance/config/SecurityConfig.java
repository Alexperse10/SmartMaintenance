package com.smartmaintenance.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configuración de Spring Security: qué rutas puede abrir cada rol (tabla 6.2 del análisis),
 * página de login propia y cifrado de contraseñas con BCrypt.
 * Las reglas "solo las suyas" (RN-15) se comprueban además en la capa de servicio.
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // Recursos públicos
                .requestMatchers("/css/**", "/js/**", "/img/**", "/login", "/error").permitAll()
                // Dashboard y API de estadísticas
                .requestMatchers("/dashboard", "/api/**").hasAnyRole("ADMINISTRADOR", "ENCARGADO")
                // Datos maestros: solo el administrador
                .requestMatchers("/usuarios/**").hasRole("ADMINISTRADOR")
                .requestMatchers("/maquinas/nueva", "/maquinas/*/editar", "/maquinas/*/baja").hasRole("ADMINISTRADOR")
                .requestMatchers("/repuestos/nuevo", "/repuestos/*/editar", "/repuestos/*/entrada").hasRole("ADMINISTRADOR")
                .requestMatchers("/repuestos").hasAnyRole("ADMINISTRADOR", "ENCARGADO", "TECNICO")
                // Planificación y gestión de órdenes
                .requestMatchers("/planes/**").hasAnyRole("ADMINISTRADOR", "ENCARGADO")
                .requestMatchers("/ordenes/mias", "/ordenes/*/empezar", "/ordenes/*/finalizar",
                                 "/ordenes/*/repuestos").hasRole("TECNICO")
                .requestMatchers("/ordenes", "/ordenes/nueva", "/ordenes/*/asignar", "/ordenes/*/cancelar")
                    .hasAnyRole("ADMINISTRADOR", "ENCARGADO")
                .requestMatchers("/averias/mias").hasRole("OPERARIO")
                .requestMatchers("/averias", "/averias/*/cerrar").hasAnyRole("ADMINISTRADOR", "ENCARGADO")
                .requestMatchers("/averias/nueva").hasAnyRole("ADMINISTRADOR", "ENCARGADO", "OPERARIO")
                // El resto (fichas, detalle...) exige haber iniciado sesión
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("email")
                .defaultSuccessUrl("/", true)
                .permitAll())
            .logout(logout -> logout
                .logoutSuccessUrl("/login?logout")
                .permitAll())
            .exceptionHandling(ex -> ex.accessDeniedPage("/acceso-denegado"));
        return http.build();
    }

    /** BCrypt: las contraseñas se guardan cifradas (RN-16). */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
