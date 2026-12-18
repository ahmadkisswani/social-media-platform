package com.socialmedia.post.repository;

import com.socialmedia.post.entity.Post;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Deleted posts are never returned. Keyset pagination on the id, scoped to one author.
 */
@Repository
public interface PostRepository extends JpaRepository<Post, Long> {

    @Query("SELECT p FROM Post p WHERE p.id = :id AND p.deletedAt IS NULL")
    Optional<Post> findActive(@Param("id") Long id);

    @Query("SELECT p FROM Post p WHERE p.id IN :ids AND p.deletedAt IS NULL ORDER BY p.id DESC")
    List<Post> findActiveByIds(@Param("ids") Collection<Long> ids);

    @Query("SELECT p FROM Post p WHERE p.userId = :userId AND p.deletedAt IS NULL ORDER BY p.id DESC")
    List<Post> findActiveByAuthor(@Param("userId") Long userId, Pageable pageable);

    @Query("""
            SELECT p FROM Post p
             WHERE p.userId = :userId AND p.id < :cursor AND p.deletedAt IS NULL
             ORDER BY p.id DESC
            """)
    List<Post> findActiveByAuthorBefore(@Param("userId") Long userId, @Param("cursor") Long cursor,
                                        Pageable pageable);
}
