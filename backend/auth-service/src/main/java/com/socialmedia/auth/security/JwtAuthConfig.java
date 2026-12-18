package com.socialmedia.auth.security;

import java.security.interfaces.RSAPublicKey;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.web.util.WebUtils;

/**
 * JWT verification with the auth-service RSA public key (RS256).
 * Every service checks the token itself, even behind the gateway (defense in depth).
 */
@Configuration
public class JwtAuthConfig {

    public static final String ISSUER = JwtTokenProvider.ISSUER;
    public static final String ACCESS_TOKEN_COOKIE = "JWT_TOKEN";

    @Bean
    public JwtDecoder jwtDecoder(@Value("${jwt.public-key-path}") String publicKeyPath) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withPublicKey((RSAPublicKey) PemKeys.readPublicKey(publicKeyPath))
                .build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(ISSUER)));
        return decoder;
    }

    /**
     * Authorization header first, then the httpOnly cookie, and only for
     * {@code /api/v1/auth/me}. Login, refresh and logout must keep working when the
     * browser still sends an expired access token.
     */
    @Bean
    public BearerTokenResolver bearerTokenResolver() {
        DefaultBearerTokenResolver header = new DefaultBearerTokenResolver();
        return request -> {
            if (!"/api/v1/auth/me".equals(request.getRequestURI())) {
                return null;
            }
            String token = header.resolve(request);
            if (token != null) {
                return token;
            }
            var cookie = WebUtils.getCookie(request, ACCESS_TOKEN_COOKIE);
            return cookie == null || cookie.getValue().isBlank() ? null : cookie.getValue();
        };
    }

    /** Turns a verified JWT into an {@link AuthenticatedUser} principal. */
    public static Converter<Jwt, AbstractAuthenticationToken> authenticatedUserConverter() {
        return jwt -> {
            Object userId = jwt.getClaim("userId");
            if (!(userId instanceof Number number)) {
                throw new InvalidBearerTokenException("Token has no userId claim");
            }
            AuthenticatedUser user = new AuthenticatedUser(number.longValue(), jwt.getSubject());
            return new UsernamePasswordAuthenticationToken(user, jwt, List.of());
        };
    }
}
