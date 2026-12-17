package com.socialmedia.post.controller;

import com.socialmedia.post.dto.CreatePostRequest;
import com.socialmedia.post.dto.PostDto;
import com.socialmedia.post.service.PostService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
@Slf4j
public class PostController {
    
    private final PostService postService;
    
    @PostMapping
    public ResponseEntity<PostDto> createPost(
            @RequestPart("post") @Valid CreatePostRequest request,
            @RequestPart(value = "image", required = false) MultipartFile image) {
        Long userId = (Long) org.springframework.web.context.request.RequestContextHolder
            .currentRequestAttributes().getAttribute("userId", 0);
        log.info("Create post request from user: {}", userId);
        PostDto post = postService.createPost(request, userId, image);
        return ResponseEntity.ok(post);
    }
    
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<PostDto>> getUserPosts(
            @PathVariable Long userId,
            @RequestParam(required = false) Long lastPostId,
            @RequestParam(defaultValue = "20") int limit) {
        log.info("Get posts for user: {}", userId);
        List<PostDto> posts = postService.getUserPosts(userId, lastPostId, limit);
        return ResponseEntity.ok(posts);
    }
}
