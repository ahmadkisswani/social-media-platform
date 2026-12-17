package com.socialmedia.auth.security;

import io.jsonwebtoken.Jwts;
import java.security.PrivateKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Issues short-lived RS256 access tokens signed with the RSA private key.
 * Other services verify them with the public key only.
 */
@Component
public class JwtTokenProvider {

    public static final String ISSUER = "social-media-auth";

    private final PrivateKey privateKey;
    private final Duration accessTokenTtl;

    public JwtTokenProvider(@Value("${jwt.private-key-path}") String privateKeyPath,
                            @Value("${jwt.access-token-ttl:PT15M}") Duration accessTokenTtl) {
        // Loaded once at startup: a missing or bad key fails fast instead of on the first login.
        this.privateKey = PemKeys.readPrivateKey(privateKeyPath);
        this.accessTokenTtl = accessTokenTtl;
    }

    public String generateToken(Long userId, String username) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(ISSUER)
                .id(UUID.randomUUID().toString())
                .subject(username)
                .claim("userId", userId)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessTokenTtl)))
                .signWith(privateKey, Jwts.SIG.RS256)
                .compact();
    }

    public Duration accessTokenTtl() {
        return accessTokenTtl;
    }
}
