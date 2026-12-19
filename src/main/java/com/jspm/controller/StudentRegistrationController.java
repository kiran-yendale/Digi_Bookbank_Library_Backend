
package com.jspm.controller;

import com.jspm.RequestDTO.StudentLookupRequest;
import com.jspm.RequestDTO.SendEmailOtpRequest;
import com.jspm.RequestDTO.VerifyEmailOtpRequest;

import com.jspm.ResponseDTO.StudentLookupResponse;
import com.jspm.ResponseDTO.ApiMessageResponse;
import com.jspm.ResponseDTO.OtpVerificationResponse;
import com.jspm.ResponseDTO.VerifiedStudentResponse;

import com.jspm.Service.StudentRegistrationService;

import jakarta.validation.Valid;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/students")
@CrossOrigin(origins = {
    "http://localhost:4200",
    "https://digi-bookbank-library-frontend.vercel.app"
})
public class StudentRegistrationController {

    private static final Logger log =
        LoggerFactory.getLogger(StudentRegistrationController.class);

    private final StudentRegistrationService registrationService;

    public StudentRegistrationController(
        StudentRegistrationService registrationService
    ) {
        this.registrationService = registrationService;
    }

    // STEP 1: Find student using mobile number
    @PostMapping("/lookup")
    public ResponseEntity<StudentLookupResponse> lookupStudent(
        @Valid @RequestBody StudentLookupRequest request
    ) {
        log.info("Student lookup request received");

        return ResponseEntity.ok(
            registrationService.lookupStudent(request)
        );
    }

    // STEP 2: Send OTP to student's entered email
    @PostMapping("/send-email-otp")
    public ResponseEntity<ApiMessageResponse> sendEmailOtp(
        @Valid @RequestBody SendEmailOtpRequest request
    ) {
        log.info("Email OTP request received");

        return ResponseEntity.ok(
            registrationService.sendEmailOtp(request)
        );
    }

    // STEP 3: Verify email OTP
    @PostMapping("/verify-email-otp")
    public ResponseEntity<OtpVerificationResponse> verifyEmailOtp(
        @Valid @RequestBody VerifyEmailOtpRequest request
    ) {
        log.info("Email OTP verification request received");

        return ResponseEntity.ok(
            registrationService.verifyEmailOtp(request)
        );
    }

    // STEP 4: Get student details after email verification
    @GetMapping("/verified-details")
    public ResponseEntity<VerifiedStudentResponse> getVerifiedStudent(
        @RequestHeader(
            value = "Authorization",
            required = false
        ) String authorization
    ) {
        String token = extractToken(authorization);

        log.info("Verified student details requested");

        return ResponseEntity.ok(
            registrationService.getVerifiedStudent(token)
        );
    }

    // STEP 5: Complete student registration with photo
    @PostMapping(
        value = "/register",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ApiMessageResponse> registerStudent(
        @RequestHeader(
            value = "Authorization",
            required = false
        ) String authorization,

        @RequestParam("photo") MultipartFile photo
    ) {
        String token = extractToken(authorization);

        log.info("Student registration submission received");

        return ResponseEntity.ok(
            registrationService.registerStudent(token, photo)
        );
    }

    // Extract Bearer registration token
    private String extractToken(String authorization) {

        if (authorization == null ||
            !authorization.startsWith("Bearer ")) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Bearer token is required."
            );
        }

        String token = authorization.substring(7).trim();

        if (token.isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Registration token is required."
            );
        }

        return token;
    }
}
