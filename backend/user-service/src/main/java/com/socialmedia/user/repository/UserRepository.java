package com.socialmedia.user.repository;

import com.socialmedia.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /** Idempotent profile creation from the user-registered event. */
    @Modifying
    @Query(value = """
            INSERT INTO users (id, username, email, full_name, created_at)
            VALUES (:id, :username, :email, :fullName, now())
            ON CONFLICT (id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(@Param("id") Long id,
                       @Param("username") String username,
                       @Param("email") String email,
                       @Param("fullName") String fullName);
}
