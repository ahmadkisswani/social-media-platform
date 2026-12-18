package com.socialmedia.user.controller;

import com.socialmedia.user.dto.UserDto;
import com.socialmedia.user.dto.UserSummary;
import com.socialmedia.user.security.AuthenticatedUser;
import com.socialmedia.user.service.UserService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ResponseEntity<UserDto> me(@AuthenticationPrincipal AuthenticatedUser me) {
        return ResponseEntity.ok(userService.getMe(me.id()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserDto> getUser(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser me) {
        return ResponseEntity.ok(userService.getProfile(id, me.id()));
    }

    @GetMapping("/{id}/followers")
    public ResponseEntity<List<UserSummary>> getFollowers(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getFollowers(id));
    }

    /** The caller follows {@code id}. */
    @PostMapping("/{id}/follow")
    public ResponseEntity<UserDto> follow(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser me) {
        return ResponseEntity.ok(userService.follow(me.id(), id));
    }

    /** The caller unfollows {@code id}. */
    @DeleteMapping("/{id}/follow")
    public ResponseEntity<UserDto> unfollow(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser me) {
        return ResponseEntity.ok(userService.unfollow(me.id(), id));
    }
}
