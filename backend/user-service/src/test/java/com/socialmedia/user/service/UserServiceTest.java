package com.socialmedia.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.socialmedia.user.dto.UserFollowedEvent;
import com.socialmedia.user.entity.Follow;
import com.socialmedia.user.entity.User;
import com.socialmedia.user.exception.NotFoundException;
import com.socialmedia.user.repository.FollowRepository;
import com.socialmedia.user.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import com.socialmedia.user.outbox.OutboxWriter;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private FollowRepository followRepository;

    @Mock
    private OutboxWriter outboxWriter;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, followRepository, outboxWriter);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1L, "alice")));
        when(userRepository.findById(2L)).thenReturn(Optional.of(user(2L, "bob")));
    }

    private static User user(Long id, String username) {
        return User.builder().id(id).username(username).email(username + "@example.com")
                .createdAt(LocalDateTime.now()).build();
    }

    @Test
    void cannotFollowYourself() {
        assertThatThrownBy(() -> userService.follow(1L, 1L)).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(followRepository, outboxWriter);
    }

    @Test
    void followSavesOnceAndPublishesAnEvent() {
        when(followRepository.existsById(any())).thenReturn(false);

        var result = userService.follow(1L, 2L);

        verify(followRepository).save(any(Follow.class));
        verify(outboxWriter).append(eq("user-followed"), eq("1"), eq("user.followed"), eq(new UserFollowedEvent(1L, 2L)));
        assertThat(result.isFollowing()).isTrue();
    }

    @Test
    void followingTwiceIsANoOp() {
        when(followRepository.existsById(any())).thenReturn(true);

        userService.follow(1L, 2L);

        verify(followRepository, never()).save(any());
        verify(outboxWriter, never()).append(anyString(), anyString(), anyString(), any());
    }

    @Test
    void followingAMissingUserIsNotFound() {
        when(userRepository.findById(3L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.follow(1L, 3L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void emailIsOnlyShownToTheOwner() {
        assertThat(userService.getMe(1L).email()).isEqualTo("alice@example.com");
        assertThat(userService.getProfile(1L, 2L).email()).isNull();
    }
}
