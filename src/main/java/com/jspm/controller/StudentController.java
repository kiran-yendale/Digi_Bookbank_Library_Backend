
package com.jspm.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.jspm.Service.StudentService;
import com.jspm.ResponseDTO.ExcelImportResponseDTO;

@RestController
@RequestMapping("/api/librarian/students")
@CrossOrigin(origins = {
    "http://localhost:4200"
    // Add your actual deployed frontend domain here.
})
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @PostMapping(
        value = "/import",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<?> importStudents(
            @RequestParam("file") MultipartFile file) {

        try {

            ExcelImportResponseDTO response =
                    studentService.importStudentsFromExcel(file);

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {

            return ResponseEntity
                    .badRequest()
                    .body(e.getMessage());

        } catch (Exception e) {

            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Student import failed. Please try again.");
        }
    }
}
