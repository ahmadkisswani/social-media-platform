package com.socialmedia.user.config;

import com.socialmedia.user.security.JwtAuthConfig;
import com.socialmedia.user.exception.Problems;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Everything requires a valid token except health checks.
 * <p>{@code GET /api/v1/users/{id}/followers} stays open for the internal call from
 * feed-service; follower lists are public on the profile page anyway.
 *
 * <p>CSRF is off because the API is stateless and the auth cookies are
 * {@code SameSite}, so browsers do not send them on cross-site writes.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/health/**", "/actuator/info").permitAll()
                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/users/{id}/followers").permitAll()
                .anyRequest().authenticated())
            .oauth2ResourceServer(oauth -> oauth
                .jwt(jwt -> jwt.jwtAuthenticationConverter(JwtAuthConfig.authenticatedUserConverter()))
                .authenticationEntryPoint(Problems.unauthorizedEntryPoint()))
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(Problems.unauthorizedEntryPoint())
                .accessDeniedHandler(Problems.accessDeniedHandler()));
        return http.build();
    }
}
