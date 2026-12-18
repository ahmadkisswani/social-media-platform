package com.socialmedia.auth.security;

import java.time.Duration;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RedisRefreshTokenStore implements RefreshTokenStore {

    private static final String ACTIVE = "auth:rt:";
    private static final String USED = "auth:rt-used:";
    private static final String REVOKED_FAMILY = "auth:rt-revoked:";

    private final StringRedisTemplate redis;

    @Override
    public void save(String tokenHash, RefreshTokenRecord record, Duration ttl) {
        redis.opsForValue().set(ACTIVE + tokenHash, record.userId() + ":" + record.familyId(), ttl);
    }

    @Override
    public Optional<RefreshTokenRecord> consume(String tokenHash) {
        // GETDEL: two parallel refreshes with the same token cannot both succeed.
        String value = redis.opsForValue().getAndDelete(ACTIVE + tokenHash);
        if (value == null) {
            return Optional.empty();
        }
        int separator = value.indexOf(':');
        return Optional.of(new RefreshTokenRecord(
                Long.valueOf(value.substring(0, separator)), value.substring(separator + 1)));
    }

    @Override
    public void markUsed(String tokenHash, String familyId, Duration ttl) {
        redis.opsForValue().set(USED + tokenHash, familyId, ttl);
    }

    @Override
    public Optional<String> findUsedFamily(String tokenHash) {
        return Optional.ofNullable(redis.opsForValue().get(USED + tokenHash));
    }

    @Override
    public void revokeFamily(String familyId, Duration ttl) {
        redis.opsForValue().set(REVOKED_FAMILY + familyId, "1", ttl);
    }

    @Override
    public boolean isFamilyRevoked(String familyId) {
        return Boolean.TRUE.equals(redis.hasKey(REVOKED_FAMILY + familyId));
    }
}
