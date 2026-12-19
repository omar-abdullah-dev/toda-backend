package com.toda.userservice.service;

import com.toda.userservice.dto.request.ChangePasswordRequest;
import com.toda.userservice.dto.request.LoginRequest;
import com.toda.userservice.dto.request.RegisterRequest;
import com.toda.userservice.dto.response.AuthResponse;
import com.toda.userservice.dto.response.CheckTokenResponse;
import com.toda.userservice.dto.response.MessageResponse;
import com.toda.userservice.entity.Role;
import com.toda.userservice.entity.Token;
import com.toda.userservice.entity.User;
import com.toda.userservice.exception.DuplicateResourceException;
import com.toda.userservice.exception.InvalidTokenException;
import com.toda.userservice.repository.TokenRepository;
import com.toda.userservice.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private TokenRepository tokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private OtpService otpService;

    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthService authService;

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
    void registerShouldSaveDisabledUserAndSendOtp() {
        RegisterRequest request = RegisterRequest.builder()
                .name("Omar")
                .email("omar@test.com")
                .password("password123")
                .build();
        when(userRepository.existsByEmail("omar@test.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("hashedPass");
        when(userRepository.save(any(User.class))).thenReturn(user);

        MessageResponse response = authService.register(request);

        assertTrue(response.getMessage().contains("Registration successful"));
        verify(otpService).generateAndSendActivationOtp(user);
    }

    @Test
    void registerShouldThrowWhenEmailAlreadyExists() {
        RegisterRequest request = RegisterRequest.builder()
                .name("Omar")
                .email("omar@test.com")
                .password("password123")
                .build();
        when(userRepository.existsByEmail("omar@test.com")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> authService.register(request));
    }

    @Test
    void activateShouldEnableUserAfterVerifyingOtp() {
        user.setEnabled(false);
        when(userRepository.findByEmail("omar@test.com")).thenReturn(Optional.of(user));

        MessageResponse response = authService.activate("omar@test.com", "12345");

        assertTrue(user.isEnabled());
        assertEquals("Account activated successfully", response.getMessage());
        verify(otpService).verifyOtp(user, "12345");
        verify(userRepository).save(user);
    }

    @Test
    void loginShouldReturnJwtAndPersistToken() {
        LoginRequest request = LoginRequest.builder()
                .email("omar@test.com")
                .password("password123")
                .build();
        when(userRepository.findByEmail("omar@test.com")).thenReturn(Optional.of(user));
        when(jwtService.createToken(user)).thenReturn("jwt-token");

        AuthResponse response = authService.login(request);

        assertEquals("jwt-token", response.getToken());
        assertEquals(1L, response.getUserId());
        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verify(tokenRepository).save(any(Token.class));
    }

    @Test
    void checkTokenShouldReturnValidDetailsForActiveToken() {
        Token stored = Token.builder().token("jwt-token").expired(false).revoked(false).user(user).build();
        when(jwtService.extractEmail("jwt-token")).thenReturn("omar@test.com");
        when(userRepository.findByEmail("omar@test.com")).thenReturn(Optional.of(user));
        when(tokenRepository.findByToken("jwt-token")).thenReturn(Optional.of(stored));
        when(jwtService.isTokenValid("jwt-token", "omar@test.com")).thenReturn(true);

        CheckTokenResponse response = authService.checkToken("Bearer jwt-token");

        assertTrue(response.isValid());
        assertEquals(1L, response.getUserId());
        assertEquals("omar@test.com", response.getEmail());
    }

    @Test
    void checkTokenShouldThrowWhenTokenIsRevoked() {
        Token revoked = Token.builder().token("jwt-token").expired(false).revoked(true).user(user).build();
        when(jwtService.extractEmail("jwt-token")).thenReturn("omar@test.com");
        when(userRepository.findByEmail("omar@test.com")).thenReturn(Optional.of(user));
        when(tokenRepository.findByToken("jwt-token")).thenReturn(Optional.of(revoked));

        assertThrows(InvalidTokenException.class, () -> authService.checkToken("Bearer jwt-token"));
    }

    @Test
    void changePasswordShouldUpdatePasswordAndRevokeExistingTokens() {
        ChangePasswordRequest request = ChangePasswordRequest.builder()
                .email("omar@test.com")
                .newPassword("newPass123")
                .confirmPassword("newPass123")
                .build();
        Token oldToken = Token.builder().token("old-token").expired(false).revoked(false).user(user).build();

        when(userRepository.findByEmail("omar@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("newPass123")).thenReturn("newHashed");
        when(tokenRepository.findAllValidTokensByUser(1L)).thenReturn(List.of(oldToken));

        authService.changePassword(request, "12345", null);

        assertEquals("newHashed", user.getPassword());
        assertTrue(oldToken.isRevoked());
        assertTrue(oldToken.isExpired());
        verify(otpService).verifyOtp(user, "12345");
    }

    @Test
    void changePasswordShouldThrowWhenPasswordsDoNotMatch() {
        ChangePasswordRequest request = ChangePasswordRequest.builder()
                .email("omar@test.com")
                .newPassword("newPass123")
                .confirmPassword("different")
                .build();

        assertThrows(IllegalArgumentException.class, () -> authService.changePassword(request, "12345", null));
    }

    @Test
    void logoutShouldRevokeAndExpireStoredToken() {
        Token stored = Token.builder().token("jwt-token").expired(false).revoked(false).user(user).build();
        when(tokenRepository.findByToken("jwt-token")).thenReturn(Optional.of(stored));

        authService.logout("Bearer jwt-token");

        assertTrue(stored.isRevoked());
        assertTrue(stored.isExpired());
        verify(tokenRepository).save(stored);
    }
}
