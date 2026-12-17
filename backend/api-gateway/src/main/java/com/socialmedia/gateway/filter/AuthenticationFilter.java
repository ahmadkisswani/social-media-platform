package com.socialmedia.gateway.filter;

import com.socialmedia.gateway.security.PemKeys;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import java.security.PublicKey;

@Slf4j
@Component
public class AuthenticationFilter extends AbstractGatewayFilterFactory<AuthenticationFilter.Config> {
    
    @Value("${jwt.public-key-path}")
    private String publicKeyPath;

    private volatile PublicKey cachedPublicKey;
    
    public AuthenticationFilter() {
        super(Config.class);
    }
    
    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            String token = extractToken(exchange);
            
            if (token == null) {
                exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                return exchange.getResponse().setComplete();
            }
            
            Claims claims;
            try {
                claims = Jwts.parser()
                    .verifyWith(publicKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            } catch (JwtException | IllegalArgumentException e) {
                log.warn("Invalid JWT token: {}", e.getMessage());
                exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                return exchange.getResponse().setComplete();
            }

            Long userId = claims.get("userId", Long.class);
            if (userId == null) {
                exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                return exchange.getResponse().setComplete();
            }

            // Forward the caller to downstream services. Incoming values are replaced, never trusted.
            ServerWebExchange authenticated = exchange.mutate()
                .request(r -> r.headers(h -> {
                    h.set("X-User-Id", userId.toString());
                    h.set("X-Username", claims.getSubject());
                }))
                .build();

            log.debug("Authenticated request for user: {}", claims.getSubject());
            return chain.filter(authenticated);
        };
    }
    
    private String extractToken(ServerWebExchange exchange) {
        String authHeader = exchange.getRequest().getHeaders().getFirst("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        
        // Check cookies
        String cookieHeader = exchange.getRequest().getHeaders().getFirst("Cookie");
        if (cookieHeader != null) {
            String[] cookies = cookieHeader.split(";");
            for (String cookie : cookies) {
                cookie = cookie.trim();
                if (cookie.startsWith("JWT_TOKEN=")) {
                    return cookie.substring("JWT_TOKEN=".length());
                }
            }
        }
        
        return null;
    }
    
    private PublicKey publicKey() {
        PublicKey key = cachedPublicKey;
        if (key == null) {
            key = PemKeys.readPublicKey(publicKeyPath);
            cachedPublicKey = key;
        }
        return key;
    }

    public static class Config {
        private String publicKeyPath;
        
        public Config() {}
        
        public Config(String publicKeyPath) {
            this.publicKeyPath = publicKeyPath;
        }
        
        public String getPublicKeyPath() {
            return publicKeyPath;
        }
        
        public void setPublicKeyPath(String publicKeyPath) {
            this.publicKeyPath = publicKeyPath;
        }
    }
}
