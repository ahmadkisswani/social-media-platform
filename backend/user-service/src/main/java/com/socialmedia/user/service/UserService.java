package com.socialmedia.user.service;

import com.socialmedia.user.dto.UserDto;
import com.socialmedia.user.dto.UserFollowedEvent;
import com.socialmedia.user.dto.UserSummary;
import com.socialmedia.user.entity.Follow;
import com.socialmedia.user.entity.User;
import com.socialmedia.user.exception.NotFoundException;
import com.socialmedia.user.repository.FollowRepository;
import com.socialmedia.user.repository.UserRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    static final String USER_FOLLOWED_TOPIC = "user-followed";

    private final UserRepository userRepository;
    private final FollowRepository followRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Transactional(readOnly = true)
    public UserDto getMe(Long me) {
        return toDto(findUser(me), false, true);
    }

    @Transactional(readOnly = true)
    public UserDto getProfile(Long userId, Long viewerId) {
        User user = findUser(userId);
        boolean following = !userId.equals(viewerId)
                && followRepository.existsById(new Follow.Key(viewerId, userId));
        return toDto(user, following, userId.equals(viewerId));
    }

    @Transactional(readOnly = true)
    public List<UserSummary> getFollowers(Long userId) {
        findUser(userId);
        return followRepository.findFollowers(userId);
    }

    /** Idempotent: following someone you already follow is a no-op. */
    @Transactional
    public UserDto follow(Long followerId, Long followeeId) {
        if (followerId.equals(followeeId)) {
            throw new IllegalArgumentException("You cannot follow yourself");
        }
        findUser(followerId);
        User followee = findUser(followeeId);

        Follow.Key key = new Follow.Key(followerId, followeeId);
        if (!followRepository.existsById(key)) {
            followRepository.save(new Follow(followerId, followeeId));
            // Keyed by follower: one user's follow events stay in order.
            kafkaTemplate.send(USER_FOLLOWED_TOPIC, String.valueOf(followerId),
                    new UserFollowedEvent(followerId, followeeId));
            log.info("User {} followed {}", followerId, followeeId);
        }
        return toDto(followee, true, false);
    }

    /** Idempotent: unfollowing someone you do not follow is a no-op. */
    @Transactional
    public UserDto unfollow(Long followerId, Long followeeId) {
        User followee = findUser(followeeId);
        followRepository.deleteById(new Follow.Key(followerId, followeeId));
        return toDto(followee, false, false);
    }

    private User findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User " + id + " not found"));
    }

    private UserDto toDto(User user, boolean isFollowing, boolean includePrivate) {
        return new UserDto(
                user.getId(),
                user.getUsername(),
                includePrivate ? user.getEmail() : null,
                user.getFullName(),
                user.getBio(),
                user.getProfilePictureUrl(),
                followRepository.countByIdFolloweeId(user.getId()),
                followRepository.countByIdFollowerId(user.getId()),
                isFollowing,
                user.getCreatedAt());
    }
}
