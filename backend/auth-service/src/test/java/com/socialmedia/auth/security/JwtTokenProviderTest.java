package com.socialmedia.auth.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Duration;
import java.util.Base64;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JwtTokenProviderTest {

    @TempDir
    static Path keys;

    private static Path privateKey;
    private static Path publicKey;
    private static Path otherPublicKey;

    @BeforeAll
    static void writeKeys() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair pair = generator.generateKeyPair();
        KeyPair other = generator.generateKeyPair();

        privateKey = writePem("jwt-private.key", "PRIVATE KEY", pair.getPrivate().getEncoded());
        publicKey = writePem("jwt-public.key", "PUBLIC KEY", pair.getPublic().getEncoded());
        otherPublicKey = writePem("other-public.key", "PUBLIC KEY", other.getPublic().getEncoded());
    }

    private static Path writePem(String name, String type, byte[] der) throws Exception {
        String body = Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(der);
        Path file = keys.resolve(name);
        Files.writeString(file, "-----BEGIN " + type + "-----\n" + body + "\n-----END " + type + "-----\n");
        return file;
    }

    @Test
    void tokenIsSignedWithRs256AndVerifiesWithThePublicKey() {
        JwtTokenProvider provider = new JwtTokenProvider(privateKey.toString(), Duration.ofHours(1));

        String token = provider.generateToken(42L, "ahmad");

        var jws = Jwts.parser()
                .verifyWith(PemKeys.readPublicKey(publicKey.toString()))
                .build()
                .parseSignedClaims(token);
        Claims claims = jws.getPayload();

        assertThat(jws.getHeader().getAlgorithm()).isEqualTo("RS256");
        assertThat(claims.getSubject()).isEqualTo("ahmad");
        assertThat(claims.getIssuer()).isEqualTo(JwtTokenProvider.ISSUER);
        assertThat(claims.get("userId", Long.class)).isEqualTo(42L);
    }

    @Test
    void tokenIsRejectedByADifferentKey() {
        String token = new JwtTokenProvider(privateKey.toString(), Duration.ofHours(1)).generateToken(42L, "ahmad");

        assertThatThrownBy(() -> Jwts.parser()
                .verifyWith(PemKeys.readPublicKey(otherPublicKey.toString()))
                .build()
                .parseSignedClaims(token))
                .isInstanceOf(JwtException.class);
    }
}
