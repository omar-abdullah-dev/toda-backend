package com.toda.userservice.service;

import com.toda.userservice.dto.request.UpdateProfileRequest;
import com.toda.userservice.dto.response.UserProfileResponse;
import com.toda.userservice.entity.User;
import com.toda.userservice.exception.ResourceNotFoundException;
import com.toda.userservice.exception.UnauthorizedActionException;
import com.toda.userservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public UserProfileResponse getUserByEmail(String email) {
        User user = findUserEntityByEmail(email);
        return mapToResponse(user);
    }

    @Transactional
    public UserProfileResponse updateProfile(String email, UpdateProfileRequest request) {
        User user = findUserEntityByEmail(email);

        if (request.getName() != null) {
            user.setName(request.getName());
        }
        if (request.getPhotoUrl() != null) {
            user.setPhotoUrl(request.getPhotoUrl());
        }

        User updatedUser = userRepository.save(user);
        return mapToResponse(updatedUser);
    }

    @Transactional
    public void deleteAccount(String email, String rawPassword) {
        User user = findUserEntityByEmail(email);
        if (!passwordEncoder.matches(rawPassword, user.getPassword())) {
            throw new UnauthorizedActionException("Invalid password");
        }
        userRepository.delete(user);
    }

    private User findUserEntityByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
    }

    private UserProfileResponse mapToResponse(User user) {
        return UserProfileResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .photoUrl(user.getPhotoUrl())
                .role(user.getRole())
                .enabled(user.isEnabled())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
