package com.jspm.Repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.jspm.Entity.StudentRegistrationEntity;

public interface StudentRegistrationRepository
    extends JpaRepository<StudentRegistrationEntity, Long> {

    boolean existsByMobileNumber(String mobileNumber);
}