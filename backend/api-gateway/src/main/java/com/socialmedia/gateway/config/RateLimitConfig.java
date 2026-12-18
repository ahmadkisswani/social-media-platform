package com.socialmedia.gateway.config;

import com.socialmedia.gateway.filter.IdentityHeaders;
import java.net.InetSocketAddress;
import java.util.Optional;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import reactor.core.publisher.Mono;

/**
 * Keys for the Redis token-bucket rate limiter (see application.yml routes).
 */
@Configuration
public class RateLimitConfig {

    /** Per user, for authenticated writes. Runs after AuthenticationFilter set the header. */
    @Bean
    @Primary
    public KeyResolver userKeyResolver() {
        return exchange -> Mono.justOrEmpty(
                exchange.getRequest().getHeaders().getFirst(IdentityHeaders.USER_ID))
                .map(id -> "user:" + id);
    }

    /**
     * Per client IP, for login and registration. Uses the socket address, not
     * X-Forwarded-For, which a client could fake. Behind a trusted load balancer,
     * switch to XForwardedRemoteAddressResolver with the proxy count.
     */
    @Bean
    public KeyResolver ipKeyResolver() {
        return exchange -> Mono.justOrEmpty(Optional.ofNullable(exchange.getRequest().getRemoteAddress())
                .map(InetSocketAddress::getAddress)
                .map(address -> "ip:" + address.getHostAddress()));
    }
}
