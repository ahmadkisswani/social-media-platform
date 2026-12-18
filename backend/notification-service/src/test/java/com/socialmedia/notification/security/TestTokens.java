package com.socialmedia.notification.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;

/**
 * Test-only RS256 keys and tokens. {@link #publicKeyPath()} is what the service
 * under test trusts; {@link #foreignToken} is signed with a different key.
 */
public final class TestTokens {

    private static final RSAKey TRUSTED = generate();
    private static final RSAKey FOREIGN = generate();
    private static final Path PUBLIC_KEY_FILE = writePublicKey(TRUSTED);

    private TestTokens() {
    }

    public static String publicKeyPath() {
        return PUBLIC_KEY_FILE.toString();
    }

    public static String tokenFor(long userId, String username) {
        return sign(TRUSTED, JwtAuthConfig.ISSUER, userId, username, Instant.now().plus(Duration.ofMinutes(5)));
    }

    public static String expiredToken(long userId) {
        return sign(TRUSTED, JwtAuthConfig.ISSUER, userId, "user" + userId, Instant.now().minus(Duration.ofMinutes(5)));
    }

    public static String wrongIssuerToken(long userId) {
        return sign(TRUSTED, "someone-else", userId, "user" + userId, Instant.now().plus(Duration.ofMinutes(5)));
    }

    public static String foreignToken(long userId) {
        return sign(FOREIGN, JwtAuthConfig.ISSUER, userId, "user" + userId, Instant.now().plus(Duration.ofMinutes(5)));
    }

    public static String bearer(String token) {
        return "Bearer " + token;
    }

    private static String sign(RSAKey key, String issuer, long userId, String username, Instant expiresAt) {
        try {
            JWTClaimsSet claims = new JWTClaimsSet.Builder()
                    .issuer(issuer)
                    .subject(username)
                    .claim("userId", userId)
                    .issueTime(Date.from(expiresAt.minus(Duration.ofMinutes(15))))
                    .expirationTime(Date.from(expiresAt))
                    .build();
            SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).build(), claims);
            jwt.sign(new RSASSASigner(key));
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
    }

    private static RSAKey generate() {
        try {
            return new RSAKeyGenerator(2048).generate();
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Path writePublicKey(RSAKey key) {
        try {
            String body = Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(key.toRSAPublicKey().getEncoded());
            Path file = Files.createTempFile("jwt-public", ".key");
            Files.writeString(file, "-----BEGIN PUBLIC KEY-----\n" + body + "\n-----END PUBLIC KEY-----\n");
            file.toFile().deleteOnExit();
            return file;
        } catch (IOException | JOSEException e) {
            throw new IllegalStateException(e);
        }
    }
}
