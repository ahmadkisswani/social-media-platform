package com.socialmedia.post.service;

import com.socialmedia.post.dto.CreatePostRequest;
import com.socialmedia.post.dto.PostDto;
import com.socialmedia.post.entity.Post;
import com.socialmedia.post.repository.PostRepository;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PostService {
    
    private final PostRepository postRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final MinioClient minioClient;
    
    @Value("${minio.bucket-name:social-media-posts}")
    private String bucketName;
    
    @Value("${minio.endpoint}")
    private String minioEndpoint;
    
    private static final String POST_CREATED_TOPIC = "post-created";
    private static final String POST_CACHE_KEY = "post:";
    
    public PostDto createPost(CreatePostRequest request, Long userId, MultipartFile image) {
        String imageUrl = null;
        
        if (image != null && !image.isEmpty()) {
            imageUrl = uploadImage(image);
        }
        
        Post post = Post.builder()
            .userId(userId)
            .content(request.getContent())
            .imageUrl(imageUrl)
            .build();
        
        Post savedPost = postRepository.save(post);
        log.info("Post created: {}", savedPost.getId());
        
        // Publish Kafka event
        PostCreatedEvent event = new PostCreatedEvent(
            savedPost.getId(),
            userId,
            savedPost.getContent(),
            imageUrl,
            savedPost.getCreatedAt()
        );
        kafkaTemplate.send(POST_CREATED_TOPIC, event);
        log.info("Published POST_CREATED event for post: {}", savedPost.getId());
        
        return mapToDto(savedPost);
    }
    
    public List<PostDto> getUserPosts(Long userId, Long lastPostId, int limit) {
        List<Post> posts;
        if (lastPostId != null) {
            posts = postRepository.findByIdLessThanOrderByIdDesc(lastPostId, 
                org.springframework.data.domain.PageRequest.of(0, limit));
        } else {
            posts = postRepository.findByUserIdOrderByCreatedAtDesc(userId);
        }
        return posts.stream().map(this::mapToDto).collect(Collectors.toList());
    }
    
    private String uploadImage(MultipartFile image) {
        try {
            boolean bucketExists = minioClient.bucketExists(
                BucketExistsArgs.builder().bucket(bucketName).build()
            );
            
            if (!bucketExists) {
                minioClient.makeBucket(
                    MakeBucketArgs.builder().bucket(bucketName).build()
                );
            }
            
            String filename = UUID.randomUUID() + "-" + image.getOriginalFilename();
            InputStream inputStream = image.getInputStream();
            
            minioClient.putObject(
                PutObjectArgs.builder()
                    .bucket(bucketName)
                    .object(filename)
                    .stream(inputStream, image.getSize(), -1)
                    .contentType(image.getContentType())
                    .build()
            );
            
            return minioEndpoint + "/" + bucketName + "/" + filename;
        } catch (Exception e) {
            log.error("Failed to upload image to MinIO", e);
            throw new RuntimeException("Failed to upload image", e);
        }
    }
    
    private PostDto mapToDto(Post post) {
        return PostDto.builder()
            .id(post.getId())
            .userId(post.getUserId())
            .content(post.getContent())
            .imageUrl(post.getImageUrl())
            .createdAt(post.getCreatedAt())
            .build();
    }
    
    // Kafka event DTO
    public record PostCreatedEvent(Long postId, Long userId, String content, String imageUrl, LocalDateTime createdAt) {}
    
    // Request DTO
    public record CreatePostRequest(String content) {}
    
    // Response DTO
    public record PostDto(Long id, Long userId, String content, String imageUrl, LocalDateTime createdAt) {}
}
