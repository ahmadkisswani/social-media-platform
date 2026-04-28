package com.socialmedia.post;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import io.minio.MinioClient;
import org.springframework.beans.factory.annotation.Value;

@SpringBootApplication
public class PostServiceApplication {
    
    @Value("${minio.endpoint}")
    private String minioEndpoint;
    
    @Value("${minio.access-key}")
    private String accessKey;
    
    @Value("${minio.secret-key}")
    private String secretKey;
    
    @Bean
    public MinioClient minioClient() {
        return MinioClient.builder()
            .endpoint(minioEndpoint)
            .credentials(accessKey, secretKey)
            .build();
    }
    
    public static void main(String[] args) {
        SpringApplication.run(PostServiceApplication.class, args);
    }
}
