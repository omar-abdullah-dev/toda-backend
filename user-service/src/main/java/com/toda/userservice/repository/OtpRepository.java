package com.toda.userservice.repository;

import com.toda.userservice.entity.Otp;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OtpRepository extends JpaRepository<Otp, Long> {

    @Query("SELECT o FROM Otp o WHERE o.user.id = :userId AND o.used = false ORDER BY o.createdAt DESC LIMIT 1")
    Optional<Otp> findLatestActiveOtpByUserId(@Param("userId") Long userId);

    @Query("SELECT o FROM Otp o WHERE o.user.email = :email AND o.used = false ORDER BY o.createdAt DESC LIMIT 1")
    Optional<Otp> findLatestActiveOtpByEmail(@Param("email") String email);

    @Query("SELECT o FROM Otp o WHERE o.user.id = :userId AND o.used = false")
    List<Otp> findActiveOtpsByUserId(@Param("userId") Long userId);
}
