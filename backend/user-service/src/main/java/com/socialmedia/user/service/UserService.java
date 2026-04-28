package com.socialmedia.user.service;

import com.socialmedia.user.dto.UserDto;
import com.socialmedia.user.entity.User;
import com.socialmedia.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {
    
    private final UserRepository userRepository;
    private final RedisTemplate<String, Object> redisTemplate;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    
    private static final String USER_CACHE_KEY = "user:";
    private static final String FOLLOWERS_CACHE_KEY = "followers:";
    private static final String USER_FOLLOWED_TOPIC = "user-followed";
    
    public UserDto getUserById(Long id) {
        String cacheKey = USER_CACHE_KEY + id;
        UserDto cached = (UserDto) redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            log.debug("Cache hit for user: {}", id);
            return cached;
        }
        
        User user = userRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("User not found"));
        
        UserDto dto = mapToDto(user, false);
        redisTemplate.opsForValue().set(cacheKey, dto);
        return dto;
    }
    
    public List<UserDto> getFollowers(Long userId) {
        String cacheKey = FOLLOWERS_CACHE_KEY + userId;
        Set<User> followers = userRepository.findById(userId)
            .map(User::getFollowers)
            .orElseThrow(() -> new IllegalArgumentException("User not found"));
        
        return followers.stream()
            .map(f -> mapToDto(f, false))
            .collect(Collectors.toList());
    }
    
    @Transactional
    public UserDto followUser(Long userId, Long targetUserId) {
        if (userId.equals(targetUserId)) {
            throw new IllegalArgumentException("Cannot follow yourself");
        }
        
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("User not found"));
        User target = userRepository.findById(targetUserId)
            .orElseThrow(() -> new IllegalArgumentException("Target user not found"));
        
        if (user.getFollowing().contains(target)) {
            throw new IllegalArgumentException("Already following this user");
        }
        
        user.getFollowing().add(target);
        target.getFollowers().add(user);
        userRepository.save(user);
        userRepository.save(target);
        
        redisTemplate.delete(USER_CACHE_KEY + targetUserId);
        redisTemplate.delete(FOLLOWERS_CACHE_KEY + targetUserId);
        
        // Publish Kafka event
        UserFollowedEvent event = new UserFollowedEvent(userId, targetUserId);
        kafkaTemplate.send(USER_FOLLOWED_TOPIC, event);
        log.info("Published USER_FOLLOWED event: {} -> {}", userId, targetUserId);
        
        return mapToDto(target, true);
    }
    
    @Transactional
    public UserDto unfollowUser(Long userId, Long targetUserId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("User not found"));
        User target = userRepository.findById(targetUserId)
            .orElseThrow(() -> new IllegalArgumentException("Target user not found"));
        
        user.getFollowing().remove(target);
        target.getFollowers().remove(user);
        userRepository.save(user);
        userRepository.save(target);
        
        redisTemplate.delete(USER_CACHE_KEY + targetUserId);
        redisTemplate.delete(FOLLOWERS_CACHE_KEY + targetUserId);
        
        return mapToDto(target, false);
    }
    
    private UserDto mapToDto(User user, boolean isFollowing) {
        return UserDto.builder()
            .id(user.getId())
            .username(user.getUsername())
            .email(user.getEmail())
            .fullName(user.getFullName())
            .bio(user.getBio())
            .profilePictureUrl(user.getProfilePictureUrl())
            .followersCount(user.getFollowers().size())
            .followingCount(user.getFollowing().size())
            .isFollowing(isFollowing)
            .createdAt(user.getCreatedAt())
            .build();
    }
    
    // Kafka event DTO
    public record UserFollowedEvent(Long followerId, Long followedId) {}
}
