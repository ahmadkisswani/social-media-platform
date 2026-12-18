package com.socialmedia.post.controller;

import com.socialmedia.post.dto.CommentDto;
import com.socialmedia.post.dto.CreateCommentRequest;
import com.socialmedia.post.dto.CreatePostRequest;
import com.socialmedia.post.dto.LikeStateDto;
import com.socialmedia.post.dto.PostDto;
import com.socialmedia.post.dto.UpdatePostRequest;
import com.socialmedia.post.security.AuthenticatedUser;
import com.socialmedia.post.service.InteractionService;
import com.socialmedia.post.service.PostService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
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
    private final InteractionService interactionService;

    /** The author is always the caller; there is no way to post as someone else. */
    @PostMapping
    public ResponseEntity<PostDto> createPost(
            @AuthenticationPrincipal AuthenticatedUser me,
            @RequestPart("post") @Valid CreatePostRequest request,
            @RequestPart(value = "image", required = false) MultipartFile image) {
        PostDto post = postService.createPost(request, me.id(), image);
        return ResponseEntity.created(URI.create("/api/v1/posts/" + post.id())).body(post);
    }

    /** Live counters for several posts at once, e.g. the posts on one feed page (at most 50). */
    @GetMapping
    public ResponseEntity<List<PostDto>> getPosts(
            @RequestParam List<Long> ids, @AuthenticationPrincipal AuthenticatedUser me) {
        return ResponseEntity.ok(postService.getPosts(ids, me.id()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PostDto> getPost(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser me) {
        return ResponseEntity.ok(postService.getPost(id, me.id()));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<PostDto>> getUserPosts(
            @PathVariable Long userId,
            @RequestParam(required = false) Long lastPostId,
            @RequestParam(defaultValue = "20") int limit,
            @AuthenticationPrincipal AuthenticatedUser me) {
        return ResponseEntity.ok(postService.getUserPosts(userId, lastPostId, limit, me.id()));
    }

    /** Only the author can edit. 403 for anyone else, 404 if it does not exist. */
    @PatchMapping("/{id}")
    public ResponseEntity<PostDto> editPost(
            @PathVariable Long id,
            @RequestBody @Valid UpdatePostRequest request,
            @AuthenticationPrincipal AuthenticatedUser me) {
        return ResponseEntity.ok(postService.editPost(id, me.id(), request.content()));
    }

    /** Only the author can delete. 403 for anyone else, 404 if it does not exist. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePost(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser me) {
        postService.deletePost(id, me.id());
        return ResponseEntity.noContent().build();
    }

    /** Idempotent: liking twice leaves one like. */
    @PutMapping("/{id}/like")
    public ResponseEntity<LikeStateDto> like(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser me) {
        return ResponseEntity.ok(interactionService.like(id, me.id()));
    }

    @DeleteMapping("/{id}/like")
    public ResponseEntity<LikeStateDto> unlike(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser me) {
        return ResponseEntity.ok(interactionService.unlike(id, me.id()));
    }

    /** Oldest first; pass the last comment id you have as {@code afterId} for the next page. */
    @GetMapping("/{id}/comments")
    public ResponseEntity<List<CommentDto>> comments(
            @PathVariable Long id,
            @RequestParam(required = false) Long afterId,
            @RequestParam(defaultValue = "20") int limit) {
        return ResponseEntity.ok(interactionService.comments(id, afterId, limit));
    }

    @PostMapping("/{id}/comments")
    public ResponseEntity<CommentDto> addComment(
            @PathVariable Long id,
            @RequestBody @Valid CreateCommentRequest request,
            @AuthenticationPrincipal AuthenticatedUser me) {
        CommentDto comment = interactionService.addComment(id, me.id(), request.content());
        return ResponseEntity.created(URI.create("/api/v1/posts/" + id + "/comments/" + comment.id())).body(comment);
    }

    /** Only the person who wrote it can delete a comment. */
    @DeleteMapping("/{id}/comments/{commentId}")
    public ResponseEntity<Void> deleteComment(
            @PathVariable Long id, @PathVariable Long commentId, @AuthenticationPrincipal AuthenticatedUser me) {
        interactionService.deleteComment(id, commentId, me.id());
        return ResponseEntity.noContent().build();
    }
}
