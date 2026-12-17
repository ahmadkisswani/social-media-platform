package com.socialmedia.user.service;

import com.socialmedia.user.dto.UserRegisteredEvent;
import com.socialmedia.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserProvisioningService {

    private final UserRepository userRepository;

    /** @return true if the profile was created, false if it already existed */
    @Transactional
    public boolean createProfile(UserRegisteredEvent event) {
        return userRepository.insertIfAbsent(
                event.userId(), event.username(), event.email(), event.fullName()) == 1;
    }
}
