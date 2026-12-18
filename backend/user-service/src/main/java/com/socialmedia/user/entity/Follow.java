package com.socialmedia.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * One row per "follower follows followee". The composite primary key makes a
 * duplicate follow impossible.
 */
@Entity
@Table(name = "follows", indexes = @Index(name = "idx_follows_followee", columnList = "followee_id, follower_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Follow {

    @EmbeddedId
    private Key id;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public Follow(Long followerId, Long followeeId) {
        this.id = new Key(followerId, followeeId);
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    @Embeddable
    @Getter
    @EqualsAndHashCode
    @NoArgsConstructor(access = AccessLevel.PROTECTED)
    @AllArgsConstructor
    public static class Key implements Serializable {

        @Column(name = "follower_id", nullable = false)
        private Long followerId;

        @Column(name = "followee_id", nullable = false)
        private Long followeeId;
    }
}
