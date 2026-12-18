package com.socialmedia.post.controller;

import com.socialmedia.post.dto.CreatePostRequest;
import com.socialmedia.post.dto.PostDto;
import com.socialmedia.post.security.AuthenticatedUser;
import com.socialmedia.post.service.PostService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;

    /** The author is always the caller; there is no way to post as someone else. */
    @PostMapping
    public ResponseEntity<PostDto> createPost(
            @AuthenticationPrincipal AuthenticatedUser me,
            @RequestPart("post") @Valid CreatePostRequest request,
            @RequestPart(value = "image", required = false) MultipartFile image) {
        PostDto post = postService.createPost(request, me.id(), image);
        return ResponseEntity.created(URI.create("/api/v1/posts/" + post.id())).body(post);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PostDto> getPost(@PathVariable Long id) {
        return ResponseEntity.ok(postService.getPost(id));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<PostDto>> getUserPosts(
            @PathVariable Long userId,
            @RequestParam(required = false) Long lastPostId,
            @RequestParam(defaultValue = "20") int limit) {
        return ResponseEntity.ok(postService.getUserPosts(userId, lastPostId, limit));
    }

    /** Only the author can delete. 403 for anyone else, 404 if it does not exist. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePost(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser me) {
        postService.deletePost(id, me.id());
        return ResponseEntity.noContent().build();
    }
}
