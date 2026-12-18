package com.socialmedia.post.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.socialmedia.post.entity.Post;
import org.springframework.data.domain.PageRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Runs the Flyway migrations on a real PostgreSQL and lets Hibernate validate the
 * entities against them. If a migration and an entity disagree, the context fails to start.
 */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class SchemaMigrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private PostRepository postRepository;

    @Test
    void postsArePagedNewestFirstPerAuthor() {
        Post first = postRepository.save(Post.builder().userId(1L).content("first").build());
        Post second = postRepository.save(Post.builder().userId(1L).content("second").build());
        postRepository.save(Post.builder().userId(2L).content("someone else").build());
        postRepository.flush();

        assertThat(postRepository.findByUserIdOrderByIdDesc(1L, PageRequest.of(0, 10)))
                .extracting(Post::getContent).containsExactly("second", "first");
        assertThat(postRepository.findByUserIdAndIdLessThanOrderByIdDesc(1L, second.getId(), PageRequest.of(0, 10)))
                .extracting(Post::getId).containsExactly(first.getId());
    }
}
