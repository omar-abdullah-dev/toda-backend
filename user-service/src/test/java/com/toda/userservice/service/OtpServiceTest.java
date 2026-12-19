package com.toda.userservice.service;

import com.toda.userservice.entity.Otp;
import com.toda.userservice.entity.User;
import com.toda.userservice.exception.InvalidOtpException;
import com.toda.userservice.repository.OtpRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OtpServiceTest {

    @Mock
    private OtpRepository otpRepository;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private OtpService otpService;

    private User user;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(otpService, "expirationMinutes", 5L);
        user = User.builder()
                .id(1L)
                .email("omar@test.com")
                .build();
    }

    @Test
    void generateAndSendActivationOtpShouldInvalidateOldAndSendFiveDigitCode() {
        Otp oldOtp = Otp.builder().id(10L).otp("11111").used(false).user(user).build();
        when(otpRepository.findActiveOtpsByUserId(1L)).thenReturn(List.of(oldOtp));

        String code = otpService.generateAndSendActivationOtp(user);

        assertEquals(5, code.length());
        assertTrue(code.matches("\\d{5}"));
        assertTrue(oldOtp.isUsed());
        verify(otpRepository).save(any(Otp.class));
        verify(emailService).sendActivationOtp("omar@test.com", code);
    }

    @Test
    void verifyOtpShouldMarkOtpAsUsedWhenValid() {
        Otp activeOtp = Otp.builder()
                .id(1L)
                .otp("54321")
                .used(false)
                .expirationTime(LocalDateTime.now().plusMinutes(5))
                .user(user)
                .build();
        when(otpRepository.findLatestActiveOtpByUserId(1L)).thenReturn(Optional.of(activeOtp));

        otpService.verifyOtp(user, "54321");

        assertTrue(activeOtp.isUsed());
        verify(otpRepository).save(activeOtp);
    }

    @Test
    void verifyOtpShouldThrowWhenCodeDoesNotMatch() {
        Otp activeOtp = Otp.builder()
                .id(1L)
                .otp("54321")
                .used(false)
                .expirationTime(LocalDateTime.now().plusMinutes(5))
                .user(user)
                .build();
        when(otpRepository.findLatestActiveOtpByUserId(1L)).thenReturn(Optional.of(activeOtp));

        assertThrows(InvalidOtpException.class, () -> otpService.verifyOtp(user, "99999"));
    }

    @Test
    void verifyOtpShouldThrowWhenExpired() {
        Otp expiredOtp = Otp.builder()
                .id(1L)
                .otp("54321")
                .used(false)
                .expirationTime(LocalDateTime.now().minusMinutes(1))
                .user(user)
                .build();
        when(otpRepository.findLatestActiveOtpByUserId(1L)).thenReturn(Optional.of(expiredOtp));

        assertThrows(InvalidOtpException.class, () -> otpService.verifyOtp(user, "54321"));
        assertTrue(expiredOtp.isUsed());
    }
}
