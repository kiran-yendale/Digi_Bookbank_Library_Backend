
package com.jspm.Repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.jspm.Entity.StudentRegistrationEntity;

public interface StudentRegistrationRepository
        extends JpaRepository<StudentRegistrationEntity, Long> {

    Optional<StudentRegistrationEntity> findByMobileNumber(
        String mobileNumber
    );

    boolean existsByMobileNumber(String mobileNumber);

    boolean existsByEmail(String email);
}
