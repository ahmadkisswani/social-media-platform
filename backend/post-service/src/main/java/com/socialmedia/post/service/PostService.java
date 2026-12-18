package com.socialmedia.post.service;

import com.socialmedia.post.dto.CreatePostRequest;
import com.socialmedia.post.dto.PostDto;
import com.socialmedia.post.entity.Post;
import com.socialmedia.post.exception.ForbiddenException;
import com.socialmedia.post.exception.NotFoundException;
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
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PostService {
    
    private final PostRepository postRepository;
    private final PostWriter postWriter;
    private final MinioClient minioClient;
    
    @Value("${minio.bucket-name:social-media-posts}")
    private String bucketName;
    
    @Value("${minio.endpoint}")
    private String minioEndpoint;
    
    static final int MAX_PAGE_SIZE = 50;
    
    public PostDto createPost(CreatePostRequest request, Long userId, MultipartFile image) {
        String imageUrl = null;
        
        if (image != null && !image.isEmpty()) {
            imageUrl = uploadImage(image);
        }
        
        Post savedPost = postWriter.create(userId, request.content(), imageUrl);
        return mapToDto(savedPost);
    }
    
    /**
     * One page of an author's posts, newest first.
     *
     * @param cursor id of the last post from the previous page, or null for the first page
     */
    @Transactional(readOnly = true)
    public List<PostDto> getUserPosts(Long userId, Long cursor, int limit) {
        PageRequest page = PageRequest.of(0, clampPageSize(limit));
        List<Post> posts = cursor == null
            ? postRepository.findByUserIdOrderByIdDesc(userId, page)
            : postRepository.findByUserIdAndIdLessThanOrderByIdDesc(userId, cursor, page);
        return posts.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PostDto getPost(Long postId) {
        return mapToDto(findPost(postId));
    }

    /**
     * Deletes a post if the caller is its author.
     * Removing it from followers' feeds comes with the post-deleted event (roadmap phase 4).
     */
    @Transactional
    public void deletePost(Long postId, Long callerId) {
        Post post = findPost(postId);
        if (!post.getUserId().equals(callerId)) {
            throw new ForbiddenException("You can only delete your own posts");
        }
        postRepository.delete(post);
        log.info("Post {} deleted by its author {}", postId, callerId);
    }

    private Post findPost(Long postId) {
        return postRepository.findById(postId)
            .orElseThrow(() -> new NotFoundException("Post " + postId + " not found"));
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
    
    private PostDto mapToDto(Post post) {
        return new PostDto(post.getId(), post.getUserId(), post.getContent(),
            post.getImageUrl(), post.getCreatedAt());
    }
}
