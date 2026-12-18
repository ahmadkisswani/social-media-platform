package com.socialmedia.auth.controller;

import static com.socialmedia.auth.security.TestTokens.bearer;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.socialmedia.auth.config.SecurityConfig;
import com.socialmedia.auth.security.JwtAuthConfig;
import com.socialmedia.auth.security.TestTokens;
import com.socialmedia.auth.service.AuthService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, JwtAuthConfig.class})
class AuthControllerSecurityTest {

    @DynamicPropertySource
    static void jwtKey(DynamicPropertyRegistry registry) {
        registry.add("jwt.public-key-path", TestTokens::publicKeyPath);
    }

    @Autowired
    private MockMvc mvc;

    @MockBean
    private AuthService authService;

    @Test
    void meReturnsTheUserFromTheToken() throws Exception {
        mvc.perform(get("/api/auth/me").header("Authorization", bearer(TestTokens.tokenFor(7, "alice"))))
                .andExpect(status().isOk());

        verify(authService).me(7L);
    }

    @Test
    void meWithoutTokenIs401() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshStillWorksWhenTheBrowserSendsAnExpiredAccessToken() throws Exception {
        mvc.perform(post("/api/auth/refresh")
                        .cookie(new Cookie("JWT_TOKEN", TestTokens.expiredToken(7)),
                                new Cookie("REFRESH_TOKEN", "opaque-refresh-token")))
                .andExpect(status().isOk());

        verify(authService).refresh(eq("opaque-refresh-token"), any());
    }

    @Test
    void registrationIsValidated() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"a\",\"email\":\"not-an-email\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }
}
