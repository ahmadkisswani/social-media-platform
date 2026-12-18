package com.socialmedia.post.controller;

import static com.socialmedia.post.security.TestTokens.bearer;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.socialmedia.post.config.SecurityConfig;
import com.socialmedia.post.dto.CreatePostRequest;
import com.socialmedia.post.dto.PostDto;
import com.socialmedia.post.exception.ForbiddenException;
import com.socialmedia.post.security.JwtAuthConfig;
import com.socialmedia.post.security.TestTokens;
import com.socialmedia.post.service.InteractionService;
import com.socialmedia.post.service.PostService;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PostController.class)
@Import({SecurityConfig.class, JwtAuthConfig.class})
class PostControllerSecurityTest {

    @DynamicPropertySource
    static void jwtKey(DynamicPropertyRegistry registry) {
        registry.add("jwt.public-key-path", TestTokens::publicKeyPath);
    }

    @Autowired
    private MockMvc mvc;

    @MockBean
    private PostService postService;

    @MockBean
    private InteractionService interactionService;

    private static MockMultipartFile postPart(String content) {
        return new MockMultipartFile("post", "", MediaType.APPLICATION_JSON_VALUE,
                ("{\"content\":\"" + content + "\"}").getBytes());
    }

    @Test
    void createsThePostAsTheCaller() throws Exception {
        when(postService.createPost(any(), eq(7L), isNull()))
                .thenReturn(new PostDto(1L, 7L, "hello", null, LocalDateTime.now(), null, 0, 0, false));

        mvc.perform(multipart("/api/v1/posts").file(postPart("hello"))
                        .header("X-User-Id", "99")
                        .header("Authorization", bearer(TestTokens.tokenFor(7, "alice"))))
                .andExpect(status().isCreated());

        verify(postService).createPost(eq(new CreatePostRequest("hello")), eq(7L), isNull());
    }

    @Test
    void rejectsBlankContent() throws Exception {
        mvc.perform(multipart("/api/v1/posts").file(postPart(" "))
                        .header("Authorization", bearer(TestTokens.tokenFor(7, "alice"))))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(postService);
    }

    @Test
    void cannotCreateWithoutToken() throws Exception {
        mvc.perform(multipart("/api/v1/posts").file(postPart("hello")))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(postService);
    }

    @Test
    void deletingSomeoneElsesPostIsForbidden() throws Exception {
        doThrow(new ForbiddenException("You can only delete your own posts"))
                .when(postService).deletePost(5L, 7L);

        mvc.perform(delete("/api/v1/posts/5").header("Authorization", bearer(TestTokens.tokenFor(7, "alice"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void authorCanDeleteOwnPost() throws Exception {
        mvc.perform(delete("/api/v1/posts/5").header("Authorization", bearer(TestTokens.tokenFor(7, "alice"))))
                .andExpect(status().isNoContent());

        verify(postService).deletePost(5L, 7L);
    }

    @Test
    void forbiddenDeleteIsAProblemResponse() throws Exception {
        doThrow(new ForbiddenException("You can only delete your own posts"))
                .when(postService).deletePost(5L, 7L);

        mvc.perform(delete("/api/v1/posts/5").header("Authorization", bearer(TestTokens.tokenFor(7, "alice"))))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.code").value("forbidden"))
                .andExpect(jsonPath("$.detail").value("You can only delete your own posts"));
    }

    @Test
    void invalidPostListsTheField() throws Exception {
        mvc.perform(multipart("/api/v1/posts").file(postPart(" "))
                        .header("Authorization", bearer(TestTokens.tokenFor(7, "alice"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("validation_failed"))
                .andExpect(jsonPath("$.errors[0].field").value("content"));
    }

    @Test
    void likeIsAlwaysByTheCaller() throws Exception {
        mvc.perform(put("/api/v1/posts/5/like")
                        .header("X-User-Id", "99")
                        .header("Authorization", bearer(TestTokens.tokenFor(7, "alice"))))
                .andExpect(status().isOk());

        verify(interactionService).like(5L, 7L);
    }

    @Test
    void editingSomeoneElsesPostIsForbidden() throws Exception {
        doThrow(new ForbiddenException("You can only edit your own posts"))
                .when(postService).editPost(5L, 7L, "changed");

        mvc.perform(patch("/api/v1/posts/5")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"changed\"}")
                        .header("Authorization", bearer(TestTokens.tokenFor(7, "alice"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("forbidden"));
    }

    @Test
    void blankCommentIsRejected() throws Exception {
        mvc.perform(post("/api/v1/posts/5/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"  \"}")
                        .header("Authorization", bearer(TestTokens.tokenFor(7, "alice"))))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(interactionService);
    }

    @Test
    void commentsNeedAToken() throws Exception {
        mvc.perform(get("/api/v1/posts/5/comments")).andExpect(status().isUnauthorized());
    }
}
