package com.toda.userservice.service;

import com.toda.userservice.entity.Otp;
import com.toda.userservice.entity.User;
import com.toda.userservice.exception.InvalidOtpException;
import com.toda.userservice.repository.OtpRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OtpService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final OtpRepository otpRepository;
    private final EmailService emailService;

    @Value("${app.otp.expiration-minutes:5}")
    private long expirationMinutes;

    @Transactional
    public String generateAndSendActivationOtp(User user) {
        String code = createOtp(user);
        emailService.sendActivationOtp(user.getEmail(), code);
        return code;
    }

    @Transactional
    public String generateAndSendPasswordResetOtp(User user) {
        String code = createOtp(user);
        emailService.sendPasswordResetOtp(user.getEmail(), code);
        return code;
    }

    @Transactional
    public void verifyOtp(User user, String otpCode) {
        Otp otp = otpRepository.findLatestActiveOtpByUserId(user.getId())
                .orElseThrow(() -> new InvalidOtpException("No active OTP found"));

        if (LocalDateTime.now().isAfter(otp.getExpirationTime())) {
            otp.setUsed(true);
            otpRepository.save(otp);
            throw new InvalidOtpException("OTP has expired");
        }

        if (!otp.getOtp().equals(otpCode)) {
            throw new InvalidOtpException("Invalid OTP code");
        }

        otp.setUsed(true);
        otpRepository.save(otp);
    }

    private String createOtp(User user) {
        invalidateActiveOtps(user.getId());

        String code = String.valueOf(10000 + SECURE_RANDOM.nextInt(90000));
        Otp otp = Otp.builder()
                .otp(code)
                .expirationTime(LocalDateTime.now().plusMinutes(expirationMinutes))
                .used(false)
                .user(user)
                .build();

        otpRepository.save(otp);
        return code;
    }

    private void invalidateActiveOtps(Long userId) {
        List<Otp> activeOtps = otpRepository.findActiveOtpsByUserId(userId);
        for (Otp activeOtp : activeOtps) {
            activeOtp.setUsed(true);
        }
        otpRepository.saveAll(activeOtps);
    }
}
