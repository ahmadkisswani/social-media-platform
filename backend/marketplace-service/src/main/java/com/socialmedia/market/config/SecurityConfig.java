package com.socialmedia.market.config;

import com.socialmedia.market.exception.Problems;
import com.socialmedia.market.security.JwtAuthConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Everything requires a valid token except health checks and API docs. Sellers' phone
 * numbers are only ever returned to signed-in callers.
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
