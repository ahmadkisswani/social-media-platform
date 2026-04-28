package com.socialmedia.feed.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "feed_items")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FeedItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private Long userId; // Feed owner
    
    @Column(nullable = false)
    private Long postId;
    
    @Column(nullable = false)
    private Long authorId;
    
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;
    
    private String imageUrl;
    
    @Column(nullable = false)
    private LocalDateTime createdAt;
    
    @Column(nullable = false)
    private boolean read;
}
