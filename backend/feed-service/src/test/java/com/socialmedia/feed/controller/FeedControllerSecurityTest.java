package com.socialmedia.feed.controller;

import static com.socialmedia.feed.security.TestTokens.bearer;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.socialmedia.feed.config.SecurityConfig;
import com.socialmedia.feed.security.JwtAuthConfig;
import com.socialmedia.feed.security.TestTokens;
import com.socialmedia.feed.service.FeedService;
import jakarta.servlet.http.Cookie;
import org.springframework.http.MediaType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(FeedController.class)
@Import({SecurityConfig.class, JwtAuthConfig.class})
class FeedControllerSecurityTest {

    @DynamicPropertySource
    static void jwtKey(DynamicPropertyRegistry registry) {
        registry.add("jwt.public-key-path", TestTokens::publicKeyPath);
    }

    @Autowired
    private MockMvc mvc;

    @MockBean
    private FeedService feedService;

    @Test
    void returnsTheCallersOwnFeedAndIgnoresAUserIdParameter() throws Exception {
        mvc.perform(get("/api/v1/feed").param("userId", "99")
                        .header("Authorization", bearer(TestTokens.tokenFor(7, "alice"))))
                .andExpect(status().isOk());

        verify(feedService).getFeed(7L, null, 20);
    }

    @Test
    void acceptsTheTokenFromTheHttpOnlyCookie() throws Exception {
        mvc.perform(get("/api/v1/feed").cookie(new Cookie("JWT_TOKEN", TestTokens.tokenFor(7, "alice"))))
                .andExpect(status().isOk());

        verify(feedService).getFeed(7L, null, 20);
    }

    @Test
    void rejectsMissingToken() throws Exception {
        mvc.perform(get("/api/v1/feed")).andExpect(status().isUnauthorized());
        verify(feedService, never()).getFeed(anyLong(), any(), anyInt());
    }

    @Test
    void rejectsTokenSignedWithAnotherKey() throws Exception {
        mvc.perform(get("/api/v1/feed").header("Authorization", bearer(TestTokens.foreignToken(7))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsExpiredToken() throws Exception {
        mvc.perform(get("/api/v1/feed").header("Authorization", bearer(TestTokens.expiredToken(7))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsTokenFromAnotherIssuer() throws Exception {
        mvc.perform(get("/api/v1/feed").header("Authorization", bearer(TestTokens.wrongIssuerToken(7))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void ignoresSpoofedIdentityHeaders() throws Exception {
        mvc.perform(get("/api/v1/feed")
                        .header("X-User-Id", "99")
                        .header("Authorization", bearer(TestTokens.tokenFor(7, "alice"))))
                .andExpect(status().isOk());

        verify(feedService).getFeed(7L, null, 20);
    }

    @Test
    void missingTokenIsAProblemResponse() throws Exception {
        mvc.perform(get("/api/v1/feed"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code").value("unauthorized"));
    }

    @Test
    void badParameterIsAProblemResponse() throws Exception {
        mvc.perform(get("/api/v1/feed").param("limit", "lots")
                        .header("Authorization", bearer(TestTokens.tokenFor(7, "alice"))))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.code").value("bad_request"));
    }

    @Test
    void unexpectedErrorsHideInternalDetails() throws Exception {
        org.mockito.Mockito.when(feedService.getFeed(7L, null, 20))
                .thenThrow(new IllegalStateException("connection to db-7 refused"));

        mvc.perform(get("/api/v1/feed").header("Authorization", bearer(TestTokens.tokenFor(7, "alice"))))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("internal_error"))
                .andExpect(jsonPath("$.detail").value("An unexpected error occurred"));
    }
}
