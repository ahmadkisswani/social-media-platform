package com.socialmedia.user.repository;

import com.socialmedia.user.dto.UserSummary;
import com.socialmedia.user.entity.Follow;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface FollowRepository extends JpaRepository<Follow, Follow.Key> {

    long countByIdFolloweeId(Long followeeId);

    long countByIdFollowerId(Long followerId);

    /** One query with a join, not one query per follower. */
    @Query("""
            SELECT new com.socialmedia.user.dto.UserSummary(u.id, u.username, u.fullName, u.profilePictureUrl)
            FROM Follow f JOIN User u ON u.id = f.id.followerId
            WHERE f.id.followeeId = :userId
            ORDER BY f.createdAt DESC
            """)
    List<UserSummary> findFollowers(@Param("userId") Long userId);
}
