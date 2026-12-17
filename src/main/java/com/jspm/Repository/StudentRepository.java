
package com.jspm.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.jspm.Entity.StudentEntity;

@Repository
public interface StudentRepository
        extends JpaRepository<StudentEntity, Long> {

    boolean existsByStudentNumber(String studentNumber);

    StudentEntity findByStudentNumber(String studentNumber);
}
