package com.socialmedia.post.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.socialmedia.post.dto.CreatePostRequest;
import com.socialmedia.post.dto.PostDto;
import com.socialmedia.post.entity.Post;
import com.socialmedia.post.exception.NotFoundException;
import com.socialmedia.post.repository.InteractionStore;
import com.socialmedia.post.repository.PostRepository;
import io.minio.MinioClient;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

@ExtendWith(MockitoExtension.class)
class PostServiceTest {

    @Mock
    private PostRepository postRepository;

    @Mock
    private PostWriter postWriter;

    @Mock
    private InteractionStore interactions;

    @Mock
    private MinioClient minioClient;

    private PostService postService;

    @BeforeEach
    void setUp() {
        postService = new PostService(postRepository, postWriter, interactions, minioClient);
    }

    @Test
    void nextPageStaysScopedToTheAuthor() {
        postService.getUserPosts(7L, 100L, 20, 1L);

        verify(postRepository).findActiveByAuthorBefore(7L, 100L, PageRequest.of(0, 20));
    }

    @Test
    void firstPageIsLimitedInTheDatabase() {
        postService.getUserPosts(7L, null, 20, 1L);

        verify(postRepository).findActiveByAuthor(7L, PageRequest.of(0, 20));
    }

    @Test
    void likedByMeIsLoadedForTheWholePageInOneQuery() {
        Post a = Post.builder().id(1L).userId(7L).content("a").likeCount(3).build();
        Post b = Post.builder().id(2L).userId(7L).content("b").build();
        when(postRepository.findActiveByAuthor(7L, PageRequest.of(0, 20))).thenReturn(List.of(a, b));
        when(interactions.likedByUser(9L, List.of(1L, 2L))).thenReturn(Set.of(1L));

        List<PostDto> page = postService.getUserPosts(7L, null, 20, 9L);

        assertThat(page).extracting(PostDto::likedByMe).containsExactly(true, false);
        assertThat(page.get(0).likeCount()).isEqualTo(3);
        verify(interactions).likedByUser(anyLong(), org.mockito.ArgumentMatchers.anyCollection());
    }

    @Test
    void aDeletedOrMissingPostIsNotFound() {
        when(postRepository.findActive(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> postService.getPost(5L, 1L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void batchReadIsCapped() {
        List<Long> tooMany = Collections.nCopies(PostService.MAX_BATCH + 1, 1L);

        assertThatThrownBy(() -> postService.getPosts(tooMany, 1L)).isInstanceOf(IllegalArgumentException.class);
        assertThat(postService.getPosts(List.of(), 1L)).isEmpty();
    }

    @Test
    void rejectsNonImageUploads() {
        var file = new org.springframework.mock.web.MockMultipartFile(
                "image", "evil.html", "text/html", "<script>".getBytes());

        assertThatThrownBy(() -> postService.createPost(new CreatePostRequest("hi"), 1L, file))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(minioClient);
    }

    @Test
    void pageSizeIsClamped() {
        assertThat(PostService.clampPageSize(0)).isEqualTo(1);
        assertThat(PostService.clampPageSize(500)).isEqualTo(PostService.MAX_PAGE_SIZE);
    }
}
