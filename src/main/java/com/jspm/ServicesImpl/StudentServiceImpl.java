
package com.jspm.ServicesImpl;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.jspm.Entity.StudentEntity;
import com.jspm.Repository.StudentRepository;
import com.jspm.RequestDTO.StudentRequestDTO;
import com.jspm.ResponseDTO.ExcelImportResponseDTO;
import com.jspm.Service.StudentService;
import com.jspm.Util.ExcelHelper;

@Service
public class StudentServiceImpl implements StudentService {

    private final StudentRepository studentRepository;

    public StudentServiceImpl(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    @Override
    @Transactional
    public ExcelImportResponseDTO importStudentsFromExcel(
            MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                    "Please select a valid student file.");
        }

        if (file.getSize() > 10 * 1024 * 1024) {
            throw new IllegalArgumentException(
                    "File size must not exceed 10 MB.");
        }

        List<StudentRequestDTO> records;

        try {
            records = ExcelHelper.excelToStudents(file);
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Unable to read student file: " + e.getMessage());
        }

        List<StudentEntity> studentsToSave = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        // Track mobile numbers from the uploaded file
        Set<String> uploadedMobileNumbers = new HashSet<>();

        int totalRecords = records.size();
        int importedRecords = 0;
        int skippedRecords = 0;

        for (int i = 0; i < records.size(); i++) {

            StudentRequestDTO dto = records.get(i);
            int excelRowNumber = i + 2;

            if (dto == null) {
                errors.add("Row " + excelRowNumber
                        + ": Empty student record.");
                skippedRecords++;
                continue;
            }

            String studentName = dto.getStudentName() == null
                    ? ""
                    : dto.getStudentName().trim();

            String mobileNumber = dto.getMobileNumber() == null
                    ? ""
                    : dto.getMobileNumber().trim();

            // Required field validation
            if (studentName.isBlank() || mobileNumber.isBlank()) {
                errors.add("Row " + excelRowNumber
                        + ": Student name and mobile number are required.");
                skippedRecords++;
                continue;
            }

            // Basic mobile number validation
            String normalizedMobile = mobileNumber.replaceAll("[\\s()-]", "");

            if (!normalizedMobile.matches("^\\+?[0-9]{10,15}$")) {
                errors.add("Row " + excelRowNumber
                        + ": Invalid mobile number: " + mobileNumber);
                skippedRecords++;
                continue;
            }

            // Duplicate check inside uploaded Excel file
            if (!uploadedMobileNumbers.add(normalizedMobile)) {
                errors.add("Row " + excelRowNumber
                        + ": Duplicate mobile number in uploaded file: "
                        + mobileNumber);
                skippedRecords++;
                continue;
            }

            // Duplicate check inside database
            if (studentRepository.existsByMobileNumber(normalizedMobile)) {
                errors.add("Row " + excelRowNumber
                        + ": Student already exists with mobile number: "
                        + mobileNumber);
                skippedRecords++;
                continue;
            }

            StudentEntity student = new StudentEntity();

            student.setStudentName(studentName);
            student.setMobileNumber(normalizedMobile);

            student.setEmail(
                    dto.getEmail() == null || dto.getEmail().isBlank()
                            ? null
                            : dto.getEmail().trim());

            student.setDepartment(
                    dto.getDepartment() == null
                            || dto.getDepartment().isBlank()
                            ? null
                            : dto.getDepartment().trim());

            student.setStudentClass(
                    dto.getStudentClass() == null
                            || dto.getStudentClass().isBlank()
                            ? null
                            : dto.getStudentClass().trim());

            studentsToSave.add(student);
            importedRecords++;
        }

        if (!studentsToSave.isEmpty()) {
            studentRepository.saveAll(studentsToSave);
        }

        String message = importedRecords
                + " students imported successfully. "
                + skippedRecords + " records skipped.";

        return new ExcelImportResponseDTO(
                totalRecords,
                importedRecords,
                skippedRecords,
                errors,
                message
        );
    }
}
