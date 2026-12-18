package com.socialmedia.post.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.socialmedia.post.dto.PostDeletedEvent;
import com.socialmedia.post.entity.Post;
import com.socialmedia.post.exception.ForbiddenException;
import com.socialmedia.post.exception.NotFoundException;
import com.socialmedia.post.outbox.OutboxWriter;
import com.socialmedia.post.repository.PostRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PostWriterTest {

    @Mock
    private PostRepository postRepository;

    @Mock
    private OutboxWriter outboxWriter;

    @InjectMocks
    private PostWriter postWriter;

    private Post postBy(long authorId) {
        Post post = Post.builder().id(5L).userId(authorId).content("original").build();
        when(postRepository.findActive(5L)).thenReturn(Optional.of(post));
        return post;
    }

    @Test
    void onlyTheAuthorCanEdit() {
        Post post = postBy(1L);

        assertThatThrownBy(() -> postWriter.edit(5L, 2L, "changed")).isInstanceOf(ForbiddenException.class);
        assertThat(post.getContent()).isEqualTo("original");

        postWriter.edit(5L, 1L, "changed");
        assertThat(post.getContent()).isEqualTo("changed");
        assertThat(post.getEditedAt()).isNotNull();
    }

    @Test
    void onlyTheAuthorCanDelete() {
        Post post = postBy(1L);

        assertThatThrownBy(() -> postWriter.delete(5L, 2L)).isInstanceOf(ForbiddenException.class);
        assertThat(post.isDeleted()).isFalse();
        verify(outboxWriter, never()).append(anyString(), anyString(), anyString(), any());
    }

    @Test
    void deleteIsSoftAndTellsTheFeeds() {
        Post post = postBy(1L);

        postWriter.delete(5L, 1L);

        assertThat(post.isDeleted()).isTrue();
        verify(postRepository, never()).delete(any());
        verify(outboxWriter).append(eq(Topics.POST_DELETED), eq("1"), eq("post.deleted"),
                eq(new PostDeletedEvent(5L, 1L)));
    }

    @Test
    void aMissingOrAlreadyDeletedPostIsNotFound() {
        when(postRepository.findActive(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> postWriter.delete(5L, 1L)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> postWriter.edit(5L, 1L, "x")).isInstanceOf(NotFoundException.class);
    }
}
