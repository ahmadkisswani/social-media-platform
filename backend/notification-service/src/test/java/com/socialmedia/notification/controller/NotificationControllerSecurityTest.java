package com.socialmedia.notification.controller;

import static com.socialmedia.notification.security.TestTokens.bearer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.socialmedia.notification.config.SecurityConfig;
import com.socialmedia.notification.security.JwtAuthConfig;
import com.socialmedia.notification.security.TestTokens;
import com.socialmedia.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(NotificationController.class)
@Import({SecurityConfig.class, JwtAuthConfig.class})
class NotificationControllerSecurityTest {

    @DynamicPropertySource
    static void jwtKey(DynamicPropertyRegistry registry) {
        registry.add("jwt.public-key-path", TestTokens::publicKeyPath);
    }

    @Autowired
    private MockMvc mvc;

    @MockBean
    private NotificationService notificationService;

    @Test
    void returnsOnlyTheCallersNotifications() throws Exception {
        mvc.perform(get("/api/notifications").param("userId", "99")
                        .header("Authorization", bearer(TestTokens.tokenFor(7, "alice"))))
                .andExpect(status().isOk());

        verify(notificationService).getNotifications(7L, null, 20);
    }

    @Test
    void rejectsMissingToken() throws Exception {
        mvc.perform(get("/api/notifications")).andExpect(status().isUnauthorized());
        verifyNoInteractions(notificationService);
    }
}
