package com.socialmedia.user.controller;

import com.socialmedia.user.dto.UserDto;
import com.socialmedia.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Slf4j
public class UserController {
    
    private final UserService userService;
    
    @GetMapping("/{id}")
    public ResponseEntity<UserDto> getUser(@PathVariable Long id) {
        log.info("Get user request: {}", id);
        UserDto user = userService.getUserById(id);
        return ResponseEntity.ok(user);
    }
    
    @GetMapping("/{id}/followers")
    public ResponseEntity<List<UserDto>> getFollowers(@PathVariable Long id) {
        log.info("Get followers request for user: {}", id);
        List<UserDto> followers = userService.getFollowers(id);
        return ResponseEntity.ok(followers);
    }
    
    @PostMapping("/{id}/follow")
    public ResponseEntity<UserDto> followUser(
            @PathVariable Long id,
            @RequestParam Long followerId) {
        log.info("Follow request: {} follows {}", followerId, id);
        UserDto result = userService.followUser(followerId, id);
        return ResponseEntity.ok(result);
    }
    
    @PostMapping("/{id}/unfollow")
    public ResponseEntity<UserDto> unfollowUser(
            @PathVariable Long id,
            @RequestParam Long followerId) {
        log.info("Unfollow request: {} unfollows {}", followerId, id);
        UserDto result = userService.unfollowUser(followerId, id);
        return ResponseEntity.ok(result);
    }
}
