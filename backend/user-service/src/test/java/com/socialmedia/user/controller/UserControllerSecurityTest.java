package com.socialmedia.user.controller;

import static com.socialmedia.user.security.TestTokens.bearer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.socialmedia.user.config.SecurityConfig;
import com.socialmedia.user.security.JwtAuthConfig;
import com.socialmedia.user.security.TestTokens;
import com.socialmedia.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, JwtAuthConfig.class})
class UserControllerSecurityTest {

    @DynamicPropertySource
    static void jwtKey(DynamicPropertyRegistry registry) {
        registry.add("jwt.public-key-path", TestTokens::publicKeyPath);
    }

    @Autowired
    private MockMvc mvc;

    @MockBean
    private UserService userService;

    @Test
    void followIsAlwaysDoneByTheCaller() throws Exception {
        mvc.perform(post("/api/users/5/follow").param("followerId", "99")
                        .header("Authorization", bearer(TestTokens.tokenFor(7, "alice"))))
                .andExpect(status().isOk());

        verify(userService).follow(7L, 5L);
    }

    @Test
    void unfollowIsAlwaysDoneByTheCaller() throws Exception {
        mvc.perform(delete("/api/users/5/follow")
                        .header("Authorization", bearer(TestTokens.tokenFor(7, "alice"))))
                .andExpect(status().isOk());

        verify(userService).unfollow(7L, 5L);
    }

    @Test
    void meReturnsTheCaller() throws Exception {
        mvc.perform(get("/api/users/me").header("Authorization", bearer(TestTokens.tokenFor(7, "alice"))))
                .andExpect(status().isOk());

        verify(userService).getMe(7L);
    }

    @Test
    void writesNeedAToken() throws Exception {
        mvc.perform(post("/api/users/5/follow")).andExpect(status().isUnauthorized());
        verifyNoInteractions(userService);
    }

    @Test
    void followerListStaysOpenForTheInternalFeedCall() throws Exception {
        mvc.perform(get("/api/users/5/followers")).andExpect(status().isOk());

        verify(userService).getFollowers(5L);
    }
}
