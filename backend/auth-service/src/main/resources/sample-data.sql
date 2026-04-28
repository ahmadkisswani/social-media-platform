-- Sample data for authdb
INSERT INTO users (username, email, password, full_name, created_at) VALUES
('john_doe', 'john@example.com', '$2a$10$encrypted_password_hash_here', 'John Doe', NOW()),
('jane_smith', 'jane@example.com', '$2a$10$encrypted_password_hash_here', 'Jane Smith', NOW()),
('bob_wilson', 'bob@example.com', '$2a$10$encrypted_password_hash_here', 'Bob Wilson', NOW());

-- Note: Use bcrypt to generate actual password hashes
-- Example: password encoder.encode("password123") in Java
