package com.jspm.Repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.jspm.Entity.RegistrationTokenEntity;

public interface RegistrationTokenRepository
    extends JpaRepository<RegistrationTokenEntity, Long> {

    Optional<RegistrationTokenEntity> findByTokenHash(String tokenHash);
}