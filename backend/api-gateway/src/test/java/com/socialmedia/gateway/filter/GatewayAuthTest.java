package com.socialmedia.gateway.filter;

import static org.assertj.core.api.Assertions.assertThat;

import io.jsonwebtoken.Jwts;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

class GatewayAuthTest {

    @TempDir
    static Path keys;

    private static KeyPair keyPair;
    private static Path publicKey;

    @BeforeAll
    static void createKeys() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        keyPair = generator.generateKeyPair();
        String body = Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(keyPair.getPublic().getEncoded());
        publicKey = keys.resolve("jwt-public.key");
        Files.writeString(publicKey, "-----BEGIN PUBLIC KEY-----\n" + body + "\n-----END PUBLIC KEY-----\n");
    }

    private static String token(String issuer, long userId) {
        return Jwts.builder()
                .issuer(issuer)
                .subject("alice")
                .claim("userId", userId)
                .expiration(Date.from(Instant.now().plusSeconds(300)))
                .signWith(keyPair.getPrivate(), Jwts.SIG.RS256)
                .compact();
    }

    private static GatewayFilter authFilter() {
        AuthenticationFilter factory = new AuthenticationFilter();
        ReflectionTestUtils.setField(factory, "publicKeyPath", publicKey.toString());
        return factory.apply(new AuthenticationFilter.Config());
    }

    /** Runs the filters in gateway order and returns what the downstream service would receive. */
    private static ServerWebExchange run(MockServerWebExchange exchange, AtomicReference<ServerWebExchange> forwarded) {
        GatewayFilterChain downstream = ex -> {
            forwarded.set(ex);
            return Mono.empty();
        };
        new StripIdentityHeadersFilter()
                .filter(exchange, ex -> authFilter().filter(ex, downstream))
                .block();
        return exchange;
    }

    @Test
    void validTokenForwardsTheVerifiedUserAndReplacesSpoofedHeaders() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/feed")
                .header("Authorization", "Bearer " + token(AuthenticationFilter.ISSUER, 7))
                .header(IdentityHeaders.USER_ID, "99"));
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();

        run(exchange, forwarded);

        assertThat(forwarded.get()).isNotNull();
        assertThat(forwarded.get().getRequest().getHeaders().get(IdentityHeaders.USER_ID)).containsExactly("7");
        assertThat(forwarded.get().getRequest().getHeaders().getFirst(IdentityHeaders.USERNAME)).isEqualTo("alice");
    }

    @Test
    void missingTokenIs401AndNothingIsForwarded() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/feed")
                .header(IdentityHeaders.USER_ID, "99"));
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();

        run(exchange, forwarded);

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(forwarded.get()).isNull();
    }

    @Test
    void wrongIssuerIs401() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/feed")
                .header("Authorization", "Bearer " + token("someone-else", 7)));
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();

        run(exchange, forwarded);

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(forwarded.get()).isNull();
    }

    @Test
    void spoofedHeadersAreStrippedEvenOnPublicRoutes() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.post("/api/v1/auth/login")
                .header(IdentityHeaders.USER_ID, "99")
                .header(IdentityHeaders.USERNAME, "admin"));
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();

        new StripIdentityHeadersFilter().filter(exchange, ex -> {
            forwarded.set(ex);
            return Mono.empty();
        }).block();

        assertThat(forwarded.get().getRequest().getHeaders().containsKey(IdentityHeaders.USER_ID)).isFalse();
        assertThat(forwarded.get().getRequest().getHeaders().containsKey(IdentityHeaders.USERNAME)).isFalse();
    }
}
