package com.socialmedia.post.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.socialmedia.post.dto.PostLikedEvent;
import com.socialmedia.post.entity.Comment;
import com.socialmedia.post.entity.Post;
import com.socialmedia.post.exception.ForbiddenException;
import com.socialmedia.post.exception.NotFoundException;
import com.socialmedia.post.outbox.OutboxWriter;
import com.socialmedia.post.repository.CommentRepository;
import com.socialmedia.post.repository.InteractionStore;
import com.socialmedia.post.repository.PostRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.PageRequest;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InteractionServiceTest {

    @Mock
    private PostRepository postRepository;

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private InteractionStore interactions;

    @Mock
    private OutboxWriter outboxWriter;

    @InjectMocks
    private InteractionService service;

    private void postExists() {
        when(postRepository.findActive(5L)).thenReturn(Optional.of(Post.builder().id(5L).userId(1L).content("p").build()));
    }

    @Test
    void firstLikeCountsAndNotifies() {
        postExists();
        when(interactions.insertLike(5L, 2L)).thenReturn(true);
        when(interactions.likeCount(5L)).thenReturn(1);

        var state = service.like(5L, 2L);

        assertThat(state.liked()).isTrue();
        assertThat(state.likeCount()).isEqualTo(1);
        verify(interactions).addToLikeCount(5L, 1);
        verify(outboxWriter).append(eq(Topics.POST_LIKED), eq("5"), eq("post.liked"), eq(new PostLikedEvent(5L, 1L, 2L)));
    }

    @Test
    void likingTwiceChangesNothingTheSecondTime() {
        postExists();
        when(interactions.insertLike(5L, 2L)).thenReturn(false);
        when(interactions.likeCount(5L)).thenReturn(1);

        var state = service.like(5L, 2L);

        assertThat(state.likeCount()).isEqualTo(1);
        verify(interactions, never()).addToLikeCount(anyLong(), anyInt());
        verify(outboxWriter, never()).append(anyString(), anyString(), anyString(), any());
    }

    @Test
    void unlikingSomethingNotLikedChangesNothing() {
        postExists();
        when(interactions.deleteLike(5L, 2L)).thenReturn(false);

        assertThat(service.unlike(5L, 2L).liked()).isFalse();
        verify(interactions, never()).addToLikeCount(anyLong(), anyInt());
    }

    @Test
    void unlikeLowersTheCount() {
        postExists();
        when(interactions.deleteLike(5L, 2L)).thenReturn(true);

        service.unlike(5L, 2L);

        verify(interactions).addToLikeCount(5L, -1);
    }

    @Test
    void cannotLikeADeletedPost() {
        when(postRepository.findActive(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.like(5L, 2L)).isInstanceOf(NotFoundException.class);
        verify(interactions, never()).insertLike(anyLong(), anyLong());
    }

    @Test
    void addingACommentCountsAndNotifies() {
        postExists();
        when(commentRepository.save(any(Comment.class))).thenAnswer(call -> {
            Comment comment = call.getArgument(0);
            comment.setId(9L);
            comment.setCreatedAt(LocalDateTime.now());
            return comment;
        });

        var comment = service.addComment(5L, 2L, "  nice car  ");

        assertThat(comment.content()).isEqualTo("nice car");
        verify(interactions).addToCommentCount(5L, 1);
        verify(outboxWriter).append(eq(Topics.COMMENT_ADDED), eq("5"), eq("comment.added"), any());
    }

    @Test
    void onlyTheWriterCanDeleteAComment() {
        Comment comment = Comment.builder().id(9L).postId(5L).userId(2L).content("c").build();
        when(commentRepository.findById(9L)).thenReturn(Optional.of(comment));

        assertThatThrownBy(() -> service.deleteComment(5L, 9L, 3L)).isInstanceOf(ForbiddenException.class);
        assertThat(comment.getDeletedAt()).isNull();
    }

    @Test
    void deletingACommentTwiceCountsOnce() {
        Comment comment = Comment.builder().id(9L).postId(5L).userId(2L).content("c").build();
        when(commentRepository.findById(9L)).thenReturn(Optional.of(comment));

        service.deleteComment(5L, 9L, 2L);
        service.deleteComment(5L, 9L, 2L);

        verify(interactions, times(1)).addToCommentCount(5L, -1);
    }

    @Test
    void aCommentFromAnotherPostIsNotFound() {
        Comment comment = Comment.builder().id(9L).postId(6L).userId(2L).content("c").build();
        when(commentRepository.findById(9L)).thenReturn(Optional.of(comment));

        assertThatThrownBy(() -> service.deleteComment(5L, 9L, 2L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void commentsArePagedAfterTheCursorWithACappedSize() {
        postExists();
        when(commentRepository.findPage(eq(5L), anyLong(), any())).thenReturn(List.of());

        service.comments(5L, null, 500);
        service.comments(5L, 40L, 10);

        verify(commentRepository).findPage(5L, 0L, PageRequest.of(0, InteractionService.MAX_PAGE_SIZE));
        verify(commentRepository).findPage(5L, 40L, PageRequest.of(0, 10));
    }
}
