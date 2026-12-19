package com.toda.userservice.controller;

import com.toda.userservice.dto.request.ChangePasswordRequest;
import com.toda.userservice.dto.request.ForgetPasswordRequest;
import com.toda.userservice.dto.request.LoginRequest;
import com.toda.userservice.dto.request.RegisterRequest;
import com.toda.userservice.dto.response.AuthResponse;
import com.toda.userservice.dto.response.CheckTokenResponse;
import com.toda.userservice.dto.response.MessageResponse;
import com.toda.userservice.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Registration, OTP verification, login, JWT validation, and password reset endpoints")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Register a new user and send activation OTP")
    public ResponseEntity<MessageResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/activate")
    @Operation(summary = "Activate user account using OTP")
    public ResponseEntity<MessageResponse> activate(
            @RequestParam String email,
            @RequestHeader("OTP") String otp) {
        return ResponseEntity.ok(authService.activate(email, otp));
    }

    @PostMapping("/regenerate-otp")
    @Operation(summary = "Generate and send a new OTP to user email")
    public ResponseEntity<MessageResponse> regenerateOtp(@RequestParam String email) {
        return ResponseEntity.ok(authService.regenerateOtp(email));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate enabled user and return JWT token")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @GetMapping("/checkToken")
    @Operation(summary = "Validate JWT signature, expiration, DB revocation, and user status")
    public ResponseEntity<CheckTokenResponse> checkToken(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        return ResponseEntity.ok(authService.checkToken(authHeader));
    }

    @PostMapping("/forgetPassword")
    @Operation(summary = "Send password reset OTP using email or valid JWT header")
    public ResponseEntity<MessageResponse> forgetPassword(
            @RequestBody(required = false) ForgetPasswordRequest request,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        String email = request != null ? request.getEmail() : null;
        return ResponseEntity.ok(authService.forgetPassword(email, authHeader));
    }

    @PostMapping("/changePassword")
    @Operation(summary = "Verify OTP, update password, and revoke previous tokens")
    public ResponseEntity<MessageResponse> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            @RequestHeader("OTP") String otp,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        return ResponseEntity.ok(authService.changePassword(request, otp, authHeader));
    }

    @PostMapping("/logout")
    @Operation(summary = "Revoke current JWT token")
    public ResponseEntity<MessageResponse> logout(@RequestHeader("Authorization") String authHeader) {
        return ResponseEntity.ok(authService.logout(authHeader));
    }
}
