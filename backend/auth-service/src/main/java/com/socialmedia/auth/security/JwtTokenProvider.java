package com.socialmedia.auth.security;

import io.jsonwebtoken.Jwts;
import java.security.PrivateKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Issues RS256 tokens signed with the RSA private key. Other services verify
 * them with the public key only, so they can never issue tokens themselves.
 */
@Component
public class JwtTokenProvider {

    private final PrivateKey privateKey;
    private final Duration expiration;

    public JwtTokenProvider(@Value("${jwt.private-key-path}") String privateKeyPath,
                            @Value("${jwt.expiration:86400}") long expirationSeconds) {
        // Loaded once at startup: a missing or bad key fails fast instead of on the first login.
        this.privateKey = PemKeys.readPrivateKey(privateKeyPath);
        this.expiration = Duration.ofSeconds(expirationSeconds);
    }

    public String generateToken(Long userId, String username) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(username)
                .claim("userId", userId)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expiration)))
                .signWith(privateKey, Jwts.SIG.RS256)
                .compact();
    }
}
