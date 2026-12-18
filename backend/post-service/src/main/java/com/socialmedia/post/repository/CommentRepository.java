package com.socialmedia.post.repository;

import com.socialmedia.post.entity.Comment;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/** A post's comments, oldest first, keyset-paged on the id. */
@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {

    @Query("""
            SELECT c FROM Comment c
             WHERE c.postId = :postId AND c.id > :afterId AND c.deletedAt IS NULL
             ORDER BY c.id ASC
            """)
    List<Comment> findPage(@Param("postId") Long postId, @Param("afterId") long afterId, Pageable pageable);
}
