package com.socialmedia.auth.security;

import com.socialmedia.auth.exception.InvalidCredentialsException;
import com.socialmedia.auth.security.RefreshTokenStore.RefreshTokenRecord;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Opaque refresh tokens with rotation and reuse detection.
 *
 * <ul>
 *   <li>Each refresh returns a new token and invalidates the old one.</li>
 *   <li>All tokens from one login share a family. If an already-used token is
 *       presented again (a sign it was stolen), the whole family is revoked.</li>
 * </ul>
 */
@Slf4j
@Service
public class RefreshTokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenStore store;
    private final Duration refreshTokenTtl;

    public RefreshTokenService(RefreshTokenStore store,
                               @Value("${jwt.refresh-token-ttl:P14D}") Duration refreshTokenTtl) {
        this.store = store;
        this.refreshTokenTtl = refreshTokenTtl;
    }

    /** Starts a new family, on login or registration. */
    public String issue(Long userId) {
        return issueInFamily(userId, UUID.randomUUID().toString());
    }

    /** Exchanges a refresh token for a new one. */
    public Rotation rotate(String token) {
        if (token == null || token.isBlank()) {
            throw new InvalidCredentialsException("Missing refresh token");
        }
        String hash = hash(token);
        RefreshTokenRecord record = store.consume(hash).orElse(null);
        if (record == null) {
            store.findUsedFamily(hash).ifPresent(family -> {
                log.warn("Refresh token reuse detected, revoking family {}", family);
                store.revokeFamily(family, refreshTokenTtl);
            });
            throw new InvalidCredentialsException("Invalid refresh token");
        }
        if (store.isFamilyRevoked(record.familyId())) {
            throw new InvalidCredentialsException("Session was revoked");
        }
        store.markUsed(hash, record.familyId(), refreshTokenTtl);
        return new Rotation(record.userId(), issueInFamily(record.userId(), record.familyId()));
    }

    /** Ends the session: the token and every token rotated from it stop working. */
    public void revoke(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        store.consume(hash(token))
                .ifPresent(record -> store.revokeFamily(record.familyId(), refreshTokenTtl));
    }

    public Duration refreshTokenTtl() {
        return refreshTokenTtl;
    }

    private String issueInFamily(Long userId, String familyId) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        store.save(hash(token), new RefreshTokenRecord(userId, familyId), refreshTokenTtl);
        return token;
    }

    static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    public record Rotation(Long userId, String refreshToken) {
    }
}
