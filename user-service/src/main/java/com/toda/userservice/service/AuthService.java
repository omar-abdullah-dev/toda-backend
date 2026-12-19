package com.toda.userservice.service;

import com.toda.userservice.dto.request.ChangePasswordRequest;
import com.toda.userservice.dto.request.LoginRequest;
import com.toda.userservice.dto.request.RegisterRequest;
import com.toda.userservice.dto.response.AuthResponse;
import com.toda.userservice.dto.response.CheckTokenResponse;
import com.toda.userservice.dto.response.MessageResponse;
import com.toda.userservice.entity.Role;
import com.toda.userservice.entity.Token;
import com.toda.userservice.entity.TokenType;
import com.toda.userservice.entity.User;
import com.toda.userservice.exception.DuplicateResourceException;
import com.toda.userservice.exception.InvalidTokenException;
import com.toda.userservice.exception.ResourceNotFoundException;
import com.toda.userservice.repository.TokenRepository;
import com.toda.userservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final TokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final OtpService otpService;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public MessageResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email is already registered: " + request.getEmail());
        }

        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .photoUrl(request.getPhotoUrl())
                .role(Role.USER)
                .enabled(false)
                .build();

        User savedUser = userRepository.save(user);
        otpService.generateAndSendActivationOtp(savedUser);

        return MessageResponse.builder()
                .message("Registration successful. Please verify the OTP sent to your email.")
                .build();
    }

    @Transactional
    public MessageResponse activate(String email, String otpCode) {
        User user = findUserByEmail(email);
        if (user.isEnabled()) {
            return MessageResponse.builder()
                    .message("Account is already activated")
                    .build();
        }

        otpService.verifyOtp(user, otpCode);
        user.setEnabled(true);
        userRepository.save(user);

        return MessageResponse.builder()
                .message("Account activated successfully")
                .build();
    }

    @Transactional
    public MessageResponse regenerateOtp(String email) {
        User user = findUserByEmail(email);
        otpService.generateAndSendActivationOtp(user);

        return MessageResponse.builder()
                .message("A new OTP has been sent to your email")
                .build();
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        User user = findUserByEmail(request.getEmail());
        String jwtToken = jwtService.createToken(user);
        saveUserToken(user, jwtToken);

        return AuthResponse.builder()
                .token(jwtToken)
                .userId(user.getId())
                .email(user.getEmail())
                .role(user.getRole().name())
                .build();
    }

    public CheckTokenResponse checkToken(String authHeader) {
        String token = extractRawToken(authHeader);

        String email;
        try {
            email = jwtService.extractEmail(token);
        } catch (Exception ex) {
            throw new InvalidTokenException("Invalid or expired token");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new InvalidTokenException("User not found for token"));

        boolean storedValid = tokenRepository.findByToken(token)
                .map(stored -> !stored.isExpired() && !stored.isRevoked())
                .orElse(false);

        if (!user.isEnabled() || !jwtService.isTokenValid(token, user.getEmail()) || !storedValid) {
            throw new InvalidTokenException("Invalid or expired token");
        }

        return CheckTokenResponse.builder()
                .valid(true)
                .userId(user.getId())
                .email(user.getEmail())
                .role(user.getRole().name())
                .build();
    }

    @Transactional
    public MessageResponse forgetPassword(String email, String authHeader) {
        String targetEmail = resolveTargetEmail(email, authHeader);
        User user = findUserByEmail(targetEmail);
        otpService.generateAndSendPasswordResetOtp(user);

        return MessageResponse.builder()
                .message("Password reset OTP sent to your email")
                .build();
    }

    @Transactional
    public MessageResponse changePassword(ChangePasswordRequest request, String otpCode, String authHeader) {
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new IllegalArgumentException("New password and confirm password do not match");
        }

        String targetEmail = resolveTargetEmail(request.getEmail(), authHeader);
        User user = findUserByEmail(targetEmail);

        otpService.verifyOtp(user, otpCode);
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        revokeAllUserTokens(user.getId());

        return MessageResponse.builder()
                .message("Password changed successfully")
                .build();
    }

    @Transactional
    public MessageResponse logout(String authHeader) {
        String token = extractRawToken(authHeader);
        Token storedToken = tokenRepository.findByToken(token)
                .orElseThrow(() -> new InvalidTokenException("Invalid token"));

        storedToken.setExpired(true);
        storedToken.setRevoked(true);
        tokenRepository.save(storedToken);

        return MessageResponse.builder()
                .message("Logged out successfully")
                .build();
    }

    private User findUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
    }

    private void saveUserToken(User user, String jwtToken) {
        Token token = Token.builder()
                .user(user)
                .token(jwtToken)
                .tokenType(TokenType.BEARER)
                .expired(false)
                .revoked(false)
                .build();
        tokenRepository.save(token);
    }

    private void revokeAllUserTokens(Long userId) {
        List<Token> validTokens = tokenRepository.findAllValidTokensByUser(userId);
        for (Token token : validTokens) {
            token.setExpired(true);
            token.setRevoked(true);
        }
        tokenRepository.saveAll(validTokens);
    }

    private String resolveTargetEmail(String email, String authHeader) {
        if (email != null && !email.isBlank()) {
            return email;
        }
        if (authHeader != null && !authHeader.isBlank()) {
            return checkToken(authHeader).getEmail();
        }
        throw new IllegalArgumentException("Email or valid token is required");
    }

    private String extractRawToken(String authHeader) {
        if (authHeader == null || authHeader.isBlank()) {
            throw new InvalidTokenException("Authorization token is missing");
        }
        if (authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7).trim();
        }
        return authHeader.trim();
    }
}
