
package com.jspm.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.jspm.Entity.RegistrationTokenEntity;

public interface RegistrationTokenRepository
        extends JpaRepository<RegistrationTokenEntity, Long> {

    // Find registration token using SHA-256 hash
    Optional<RegistrationTokenEntity>
    findByTokenHash(String tokenHash);

    // Check whether an unused token exists for a mobile number
    Optional<RegistrationTokenEntity>
    findByMobileNumberAndUsedFalse(String mobileNumber);

    // Find valid unused token
    Optional<RegistrationTokenEntity>
    findByTokenHashAndUsedFalseAndExpiresAtAfter(
        String tokenHash,
        LocalDateTime currentTime
    );
}
