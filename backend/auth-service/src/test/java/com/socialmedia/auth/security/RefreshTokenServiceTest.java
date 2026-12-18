package com.socialmedia.auth.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.socialmedia.auth.exception.InvalidCredentialsException;
import java.time.Duration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RefreshTokenServiceTest {

    private RefreshTokenService service;
    private InMemoryStore store;

    @BeforeEach
    void setUp() {
        store = new InMemoryStore();
        service = new RefreshTokenService(store, Duration.ofDays(14));
    }

    @Test
    void rotationReturnsANewTokenForTheSameUser() {
        String first = service.issue(7L);

        RefreshTokenService.Rotation rotation = service.rotate(first);

        assertThat(rotation.userId()).isEqualTo(7L);
        assertThat(rotation.refreshToken()).isNotEqualTo(first);
    }

    @Test
    void aTokenWorksOnlyOnce() {
        String first = service.issue(7L);
        service.rotate(first);

        assertThatThrownBy(() -> service.rotate(first)).isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void reusingAnOldTokenRevokesTheWholeSession() {
        String first = service.issue(7L);
        String second = service.rotate(first).refreshToken();

        // An attacker replays the stolen first token...
        assertThatThrownBy(() -> service.rotate(first)).isInstanceOf(InvalidCredentialsException.class);

        // ...so the legitimate newer token stops working too.
        assertThatThrownBy(() -> service.rotate(second)).isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void logoutRevokesTheSession() {
        String token = service.issue(7L);

        service.revoke(token);

        assertThatThrownBy(() -> service.rotate(token)).isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void sessionsAreIndependent() {
        String laptop = service.issue(7L);
        String phone = service.issue(7L);

        service.revoke(laptop);

        assertThat(service.rotate(phone).userId()).isEqualTo(7L);
    }

    @Test
    void onlyHashesAreStored() {
        String token = service.issue(7L);

        assertThat(store.active).doesNotContainKey(token);
        assertThat(store.active).containsKey(RefreshTokenService.hash(token));
    }

    @Test
    void missingTokenIsRejected() {
        assertThatThrownBy(() -> service.rotate(null)).isInstanceOf(InvalidCredentialsException.class);
    }

    private static final class InMemoryStore implements RefreshTokenStore {

        final Map<String, RefreshTokenRecord> active = new HashMap<>();
        final Map<String, String> used = new HashMap<>();
        final Set<String> revoked = new HashSet<>();

        @Override
        public void save(String tokenHash, RefreshTokenRecord record, Duration ttl) {
            active.put(tokenHash, record);
        }

        @Override
        public Optional<RefreshTokenRecord> consume(String tokenHash) {
            return Optional.ofNullable(active.remove(tokenHash));
        }

        @Override
        public void markUsed(String tokenHash, String familyId, Duration ttl) {
            used.put(tokenHash, familyId);
        }

        @Override
        public Optional<String> findUsedFamily(String tokenHash) {
            return Optional.ofNullable(used.get(tokenHash));
        }

        @Override
        public void revokeFamily(String familyId, Duration ttl) {
            revoked.add(familyId);
        }

        @Override
        public boolean isFamilyRevoked(String familyId) {
            return revoked.contains(familyId);
        }
    }
}
