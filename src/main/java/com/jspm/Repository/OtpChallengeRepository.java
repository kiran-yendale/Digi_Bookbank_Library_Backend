package com.jspm.Repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.jspm.Entity.OtpChallengeEntity;

public interface OtpChallengeRepository
    extends JpaRepository<OtpChallengeEntity, Long> {

    Optional<OtpChallengeEntity>
    findTopByMobileNumberOrderByCreatedAtDesc(String mobileNumber);
}