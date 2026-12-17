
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
        Set<String> uploadedNumbers = new HashSet<>();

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

            String studentNumber = dto.getStudentNumber() == null
                    ? ""
                    : dto.getStudentNumber().trim();

            if (studentName.isBlank() || studentNumber.isBlank()) {
                errors.add("Row " + excelRowNumber
                        + ": Student name and student number are required.");
                skippedRecords++;
                continue;
            }

            if (!uploadedNumbers.add(studentNumber)) {
                errors.add("Row " + excelRowNumber
                        + ": Duplicate student number in uploaded file: "
                        + studentNumber);
                skippedRecords++;
                continue;
            }

            if (studentRepository.existsByStudentNumber(studentNumber)) {
                errors.add("Row " + excelRowNumber
                        + ": Student already exists: " + studentNumber);
                skippedRecords++;
                continue;
            }

            StudentEntity student = new StudentEntity();

            student.setStudentName(studentName);
            student.setStudentNumber(studentNumber);

            student.setDepartment(
                    dto.getDepartment() == null
                            ? null
                            : dto.getDepartment().trim());

            student.setStudentClass(
                    dto.getStudentClass() == null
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
