package com.socialmedia.post.service;

import com.socialmedia.post.dto.CreatePostRequest;
import com.socialmedia.post.dto.PostDto;
import com.socialmedia.post.entity.Post;
import com.socialmedia.post.exception.NotFoundException;
import com.socialmedia.post.repository.InteractionStore;
import com.socialmedia.post.repository.PostRepository;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PostService {
    
    private final PostRepository postRepository;
    private final PostWriter postWriter;
    private final InteractionStore interactions;
    private final MinioClient minioClient;
    
    @Value("${minio.bucket-name:social-media-posts}")
    private String bucketName;
    
    @Value("${minio.endpoint}")
    private String minioEndpoint;
    
    static final int MAX_PAGE_SIZE = 50;
    
    static final int MAX_BATCH = 50;

    public PostDto createPost(CreatePostRequest request, Long userId, MultipartFile image) {
        String imageUrl = null;

        if (image != null && !image.isEmpty()) {
            imageUrl = uploadImage(image);
        }

        Post savedPost = postWriter.create(userId, request.content(), imageUrl);
        return toDto(savedPost, false);
    }

    /**
     * One page of an author's posts, newest first.
     *
     * @param cursor id of the last post from the previous page, or null for the first page
     */
    @Transactional(readOnly = true)
    public List<PostDto> getUserPosts(Long userId, Long cursor, int limit, Long viewerId) {
        PageRequest page = PageRequest.of(0, clampPageSize(limit));
        List<Post> posts = cursor == null
            ? postRepository.findActiveByAuthor(userId, page)
            : postRepository.findActiveByAuthorBefore(userId, cursor, page);
        return withViewerState(posts, viewerId);
    }

    @Transactional(readOnly = true)
    public PostDto getPost(Long postId, Long viewerId) {
        return withViewerState(List.of(findPost(postId)), viewerId).get(0);
    }

    /** Several posts at once (the feed shows copies; this adds live counters). Deleted ones are left out. */
    @Transactional(readOnly = true)
    public List<PostDto> getPosts(List<Long> ids, Long viewerId) {
        if (ids.size() > MAX_BATCH) {
            throw new IllegalArgumentException("Ask for at most " + MAX_BATCH + " posts at once");
        }
        return ids.isEmpty() ? List.of() : withViewerState(postRepository.findActiveByIds(ids), viewerId);
    }

    public PostDto editPost(Long postId, Long callerId, String content) {
        Post post = postWriter.edit(postId, callerId, content);
        return getPost(post.getId(), callerId);
    }

    /** Soft delete by the author; 403 for anyone else, 404 if it does not exist. */
    public void deletePost(Long postId, Long callerId) {
        postWriter.delete(postId, callerId);
    }

    private Post findPost(Long postId) {
        return postRepository.findActive(postId)
            .orElseThrow(() -> new NotFoundException("Post " + postId + " not found"));
    }

    /** likedByMe for a whole page in one query, not one per post. */
    private List<PostDto> withViewerState(List<Post> posts, Long viewerId) {
        Set<Long> liked = viewerId == null
            ? Set.of()
            : interactions.likedByUser(viewerId, posts.stream().map(Post::getId).toList());
        return posts.stream().map(post -> toDto(post, liked.contains(post.getId()))).toList();
    }

    static int clampPageSize(int limit) {
        return Math.max(1, Math.min(limit, MAX_PAGE_SIZE));
    }

    private static final Map<String, String> ALLOWED_IMAGE_TYPES = Map.of(
        "image/jpeg", "jpg",
        "image/png", "png",
        "image/webp", "webp",
        "image/gif", "gif");

    private String uploadImage(MultipartFile image) {
        // Never trust the client file name: the object key is a random UUID plus a known extension.
        String extension = ALLOWED_IMAGE_TYPES.get(image.getContentType());
        if (extension == null) {
            throw new IllegalArgumentException("Only JPEG, PNG, WebP or GIF images are allowed");
        }
        try {
            boolean bucketExists = minioClient.bucketExists(
                BucketExistsArgs.builder().bucket(bucketName).build()
            );
            
            if (!bucketExists) {
                minioClient.makeBucket(
                    MakeBucketArgs.builder().bucket(bucketName).build()
                );
            }
            
            String filename = UUID.randomUUID() + "." + extension;
            try (InputStream inputStream = image.getInputStream()) {
                minioClient.putObject(
                    PutObjectArgs.builder()
                        .bucket(bucketName)
                        .object(filename)
                        .stream(inputStream, image.getSize(), -1)
                        .contentType(image.getContentType())
                        .build()
                );
            }

            return minioEndpoint + "/" + bucketName + "/" + filename;
        } catch (Exception e) {
            log.error("Failed to upload image to MinIO", e);
            throw new RuntimeException("Failed to upload image", e);
        }
    }
    
    private static PostDto toDto(Post post, boolean likedByMe) {
        return new PostDto(post.getId(), post.getUserId(), post.getContent(), post.getImageUrl(),
            post.getCreatedAt(), post.getEditedAt(), post.getLikeCount(), post.getCommentCount(), likedByMe);
    }
}
