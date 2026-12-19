package com.toda.userservice.service;

import com.toda.userservice.dto.request.UpdateProfileRequest;
import com.toda.userservice.dto.response.UserProfileResponse;
import com.toda.userservice.entity.Role;
import com.toda.userservice.entity.User;
import com.toda.userservice.exception.ResourceNotFoundException;
import com.toda.userservice.exception.UnauthorizedActionException;
import com.toda.userservice.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private User user;

    @BeforeEach
    void setUp() {
        user = User.builder()
                .id(1L)
                .name("Omar")
                .email("omar@test.com")
                .password("encodedPass")
                .role(Role.USER)
                .enabled(true)
                .build();
    }

    @Test
    void getUserByEmailShouldReturnProfile() {
        when(userRepository.findByEmail("omar@test.com")).thenReturn(Optional.of(user));

        UserProfileResponse response = userService.getUserByEmail("omar@test.com");

        assertEquals("Omar", response.getName());
        assertEquals("omar@test.com", response.getEmail());
    }

    @Test
    void getUserByEmailShouldThrowWhenNotFound() {
        when(userRepository.findByEmail("missing@test.com")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> userService.getUserByEmail("missing@test.com"));
    }

    @Test
    void updateProfileShouldUpdateNameAndPhotoUrl() {
        UpdateProfileRequest request = UpdateProfileRequest.builder()
                .name("Omar Updated")
                .photoUrl("https://example.com/avatar.png")
                .build();
        when(userRepository.findByEmail("omar@test.com")).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        UserProfileResponse response = userService.updateProfile("omar@test.com", request);

        assertEquals("Omar Updated", response.getName());
        assertEquals("https://example.com/avatar.png", response.getPhotoUrl());
    }

    @Test
    void deleteAccountShouldDeleteWhenPasswordMatches() {
        when(userRepository.findByEmail("omar@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("rawPass", "encodedPass")).thenReturn(true);

        userService.deleteAccount("omar@test.com", "rawPass");

        verify(userRepository).delete(user);
    }

    @Test
    void deleteAccountShouldThrowWhenPasswordIsWrong() {
        when(userRepository.findByEmail("omar@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrongPass", "encodedPass")).thenReturn(false);

        assertThrows(UnauthorizedActionException.class,
                () -> userService.deleteAccount("omar@test.com", "wrongPass"));
    }
}
