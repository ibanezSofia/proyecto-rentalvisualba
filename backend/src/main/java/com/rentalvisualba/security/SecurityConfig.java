package com.rentalvisualba.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import java.util.List;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    private final SessionAuthenticationFilter sessionAuthenticationFilter;
    private final CustomerSessionAuthenticationFilter customerSessionAuthenticationFilter;
    private final String allowedOrigins;

    public SecurityConfig(
        SessionAuthenticationFilter sessionAuthenticationFilter,
        CustomerSessionAuthenticationFilter customerSessionAuthenticationFilter,
        @Value("${app.cors.allowed-origins:http://localhost:3000}") String allowedOrigins
    ) {
        this.sessionAuthenticationFilter = sessionAuthenticationFilter;
        this.customerSessionAuthenticationFilter = customerSessionAuthenticationFilter;
        this.allowedOrigins = allowedOrigins;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> {
            CookieCsrfTokenRepository repo = CookieCsrfTokenRepository.withHttpOnlyFalse();
            repo.setCookieCustomizer(cookie -> cookie.sameSite("None").secure(true));
            csrf.csrfTokenRepository(repo)
                .ignoringRequestMatchers(
                    "/api/v1/auth/login",
                    "/api/v1/auth/logout",
                    "/api/v1/customer/auth/**"
                );
        })
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/v1/auth/login", "/api/v1/auth/logout", "/api/v1/auth/me", "/api/v1/auth/csrf", "/error").permitAll()
                .requestMatchers(
                    "/api/v1/customer/auth/register",
                    "/api/v1/customer/auth/login",
                    "/api/v1/customer/auth/logout"
                ).permitAll()
                .requestMatchers("/api/v1/customer/**").hasRole("CUSTOMER")
                .requestMatchers(
                    "/api/v1/public/pre-reservations",
                    "/api/v1/public/pre-reservations/**"
                ).denyAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/public/equipment", "/api/v1/public/catalog").permitAll()
                .anyRequest().authenticated())
            .exceptionHandling(ex -> ex.authenticationEntryPoint(
                (request, response, exception) -> response.sendError(jakarta.servlet.http.HttpServletResponse.SC_UNAUTHORIZED)))
            .addFilterBefore(customerSessionAuthenticationFilter, AnonymousAuthenticationFilter.class)
            .addFilterBefore(sessionAuthenticationFilter, AnonymousAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(
            java.util.Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList()
        );
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Content-Type", "X-XSRF-TOKEN"));
        configuration.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
