package com.socialmedia.gateway.filter;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Removes identity headers sent by clients on every route, before anything else
 * runs. Only {@link AuthenticationFilter} may set them, from a verified token.
 */
@Component
public class StripIdentityHeadersFilter implements GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerWebExchange cleaned = exchange.mutate()
                .request(r -> r.headers(h -> {
                    h.remove(IdentityHeaders.USER_ID);
                    h.remove(IdentityHeaders.USERNAME);
                }))
                .build();
        return chain.filter(cleaned);
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
