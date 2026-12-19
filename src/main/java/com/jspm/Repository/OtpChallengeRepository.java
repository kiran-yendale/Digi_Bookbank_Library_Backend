
package com.jspm.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.jspm.Entity.OtpChallengeEntity;

public interface OtpChallengeRepository
        extends JpaRepository<OtpChallengeEntity, Long> {

    // Latest OTP challenge for a mobile number
    Optional<OtpChallengeEntity>
    findTopByMobileNumberOrderByCreatedAtDesc(
        String mobileNumber
    );

    // Latest OTP challenge for mobile number and email
    Optional<OtpChallengeEntity>
    findTopByMobileNumberAndEmailOrderByCreatedAtDesc(
        String mobileNumber,
        String email
    );

    // Find challenges created after a particular time
    Optional<OtpChallengeEntity>
    findTopByMobileNumberAndEmailAndCreatedAtAfterOrderByCreatedAtDesc(
        String mobileNumber,
        String email,
        LocalDateTime createdAt
    );
}
