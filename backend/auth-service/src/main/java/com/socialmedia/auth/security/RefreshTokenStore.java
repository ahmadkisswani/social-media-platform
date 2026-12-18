package com.socialmedia.auth.security;

import java.time.Duration;
import java.util.Optional;

/**
 * Storage for refresh tokens. Only SHA-256 hashes are stored, never the tokens.
 */
public interface RefreshTokenStore {

    void save(String tokenHash, RefreshTokenRecord record, Duration ttl);

    /** Atomically reads and removes the token, so it can be used only once. */
    Optional<RefreshTokenRecord> consume(String tokenHash);

    void markUsed(String tokenHash, String familyId, Duration ttl);

    /** Family of a token that was already rotated, if someone presents it again. */
    Optional<String> findUsedFamily(String tokenHash);

    void revokeFamily(String familyId, Duration ttl);

    boolean isFamilyRevoked(String familyId);

    record RefreshTokenRecord(Long userId, String familyId) {
    }
}
