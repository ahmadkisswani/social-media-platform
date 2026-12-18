package com.socialmedia.auth.security;

import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/**
 * Both tokens live in httpOnly cookies, so page scripts can never read them.
 * The refresh cookie is only sent to the auth endpoints.
 */
@Component
public class AuthCookies {

    public static final String ACCESS_TOKEN = "JWT_TOKEN";
    public static final String REFRESH_TOKEN = "REFRESH_TOKEN";
    private static final String REFRESH_PATH = "/api/v1/auth";

    private final boolean secure;

    public AuthCookies(@Value("${auth.cookies.secure:true}") boolean secure) {
        this.secure = secure;
    }

    public void write(HttpServletResponse response, String accessToken, Duration accessTtl,
                      String refreshToken, Duration refreshTtl) {
        add(response, cookie(ACCESS_TOKEN, accessToken, "/", "Lax", accessTtl));
        add(response, cookie(REFRESH_TOKEN, refreshToken, REFRESH_PATH, "Strict", refreshTtl));
    }

    public void clear(HttpServletResponse response) {
        add(response, cookie(ACCESS_TOKEN, "", "/", "Lax", Duration.ZERO));
        add(response, cookie(REFRESH_TOKEN, "", REFRESH_PATH, "Strict", Duration.ZERO));
    }

    private ResponseCookie cookie(String name, String value, String path, String sameSite, Duration maxAge) {
        return ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(secure)
                .sameSite(sameSite)
                .path(path)
                .maxAge(maxAge)
                .build();
    }

    private static void add(HttpServletResponse response, ResponseCookie cookie) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
