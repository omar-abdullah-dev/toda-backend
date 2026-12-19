package com.toda.userservice.service;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String fromEmail;

    public void sendActivationOtp(String toEmail, String otp) {
        String subject = "ToDa Account Activation OTP";
        String body = "Your account activation code is: " + otp + "\nThis code expires in 5 minutes.";
        sendEmail(toEmail, subject, body, otp);
    }

    public void sendPasswordResetOtp(String toEmail, String otp) {
        String subject = "ToDa Password Reset OTP";
        String body = "Your password reset code is: " + otp + "\nThis code expires in 5 minutes.";
        sendEmail(toEmail, subject, body, otp);
    }

    private void sendEmail(String toEmail, String subject, String body, String otp) {
        if (fromEmail == null || fromEmail.isBlank()) {
            logger.info("Mail credentials not configured. OTP for {}: {}", toEmail, otp);
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(toEmail);
        message.setSubject(subject);
        message.setText(body);
        mailSender.send(message);
    }
}
