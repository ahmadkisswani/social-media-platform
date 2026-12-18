package com.socialmedia.auth.service;

import com.socialmedia.auth.dto.AuthResponse;
import com.socialmedia.auth.dto.LoginRequest;
import com.socialmedia.auth.dto.RegisterRequest;
import com.socialmedia.auth.entity.User;
import com.socialmedia.auth.exception.ConflictException;
import com.socialmedia.auth.exception.InvalidCredentialsException;
import com.socialmedia.auth.messaging.UserRegisteredEvent;
import com.socialmedia.auth.outbox.OutboxWriter;
import com.socialmedia.auth.repository.UserRepository;
import com.socialmedia.auth.security.AuthCookies;
import com.socialmedia.auth.security.JwtTokenProvider;
import com.socialmedia.auth.security.RefreshTokenService;
import com.socialmedia.auth.security.RefreshTokenService.Rotation;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    static final String USER_REGISTERED_TOPIC = "user-registered";

    private static final String INVALID_LOGIN = "Invalid username or password";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenService refreshTokenService;
    private final AuthCookies authCookies;
    private final OutboxWriter outboxWriter;

    /** Lazily computed hash, compared against when the username does not exist. */
    private volatile String dummyHash;

    @Transactional
    public AuthResponse register(RegisterRequest request, HttpServletResponse response) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new ConflictException("Username is already taken");
        }
        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email is already in use");
        }

        User user = userRepository.save(User.builder()
                .username(request.getUsername())
                .email(email)
                .password(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName())
                .build());

        // Same transaction as the new user: both are saved, or neither is.
        outboxWriter.append(USER_REGISTERED_TOPIC, String.valueOf(user.getId()), "user.registered",
                new UserRegisteredEvent(user.getId(), user.getUsername(), user.getEmail(), user.getFullName()));
        log.info("User registered: id={}", user.getId());

        startSession(user, response);
        return toResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request, HttpServletResponse response) {
        User user = userRepository.findByUsername(request.getUsername()).orElse(null);
        if (user == null) {
            // Same BCrypt cost as a real check, so response time does not reveal which usernames exist.
            passwordEncoder.matches(request.getPassword(), dummyHash());
            throw new InvalidCredentialsException(INVALID_LOGIN);
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new InvalidCredentialsException(INVALID_LOGIN);
        }

        startSession(user, response);
        return toResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse refresh(String refreshToken, HttpServletResponse response) {
        Rotation rotation = refreshTokenService.rotate(refreshToken);
        User user = userRepository.findById(rotation.userId())
                .orElseThrow(() -> new InvalidCredentialsException("Account no longer exists"));
        authCookies.write(response,
                jwtTokenProvider.generateToken(user.getId(), user.getUsername()), jwtTokenProvider.accessTokenTtl(),
                rotation.refreshToken(), refreshTokenService.refreshTokenTtl());
        return toResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse me(Long userId) {
        return userRepository.findById(userId)
                .map(AuthService::toResponse)
                .orElseThrow(() -> new InvalidCredentialsException("Account no longer exists"));
    }

    public void logout(String refreshToken, HttpServletResponse response) {
        refreshTokenService.revoke(refreshToken);
        authCookies.clear(response);
    }

    private void startSession(User user, HttpServletResponse response) {
        authCookies.write(response,
                jwtTokenProvider.generateToken(user.getId(), user.getUsername()), jwtTokenProvider.accessTokenTtl(),
                refreshTokenService.issue(user.getId()), refreshTokenService.refreshTokenTtl());
    }

    private String dummyHash() {
        String hash = dummyHash;
        if (hash == null) {
            hash = passwordEncoder.encode("timing-equalizer-not-a-real-password");
            dummyHash = hash;
        }
        return hash;
    }

    private static AuthResponse toResponse(User user) {
        return AuthResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .profilePictureUrl(user.getProfilePictureUrl())
                .build();
    }
}
