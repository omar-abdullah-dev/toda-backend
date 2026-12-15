package com.toda.userservice.repository;

import com.toda.userservice.entity.Otp;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OtpRepository extends JpaRepository<Otp, Long> {

    Optional<Otp> findTopByUserIdAndUsedFalseOrderByCreatedAtDesc(Long userId);

    Optional<Otp> findTopByUserEmailAndUsedFalseOrderByCreatedAtDesc(String email);

    List<Otp> findAllByUserIdAndUsedFalse(Long userId);
}
