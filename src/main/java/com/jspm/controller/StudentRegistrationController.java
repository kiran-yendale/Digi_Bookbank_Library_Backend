
package com.jspm.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.jspm.RequestDTO.SendOtpRequest;
import com.jspm.RequestDTO.VerifyOtpRequest;

import com.jspm.ResponseDTO.ApiMessageResponse;
import com.jspm.ResponseDTO.OtpVerificationResponse;
import com.jspm.ResponseDTO.VerifiedStudentResponse;

import com.jspm.Service.StudentRegistrationService;

@RestController
@RequestMapping("/api/students")
@CrossOrigin(origins = {
    "http://localhost:4200",
    "https://digi-bookbank-library-frontend.vercel.app"
})
public class StudentRegistrationController {

    private final StudentRegistrationService registrationService;

    public StudentRegistrationController(
        StudentRegistrationService registrationService
    ) {
        this.registrationService = registrationService;
    }

    // STEP 1: Send OTP
    @PostMapping("/send-otp")
    public ResponseEntity<ApiMessageResponse> sendOtp(
        @RequestBody SendOtpRequest request
    ) {
        return ResponseEntity.ok(
            registrationService.sendOtp(request)
        );
    }

    // STEP 2: Verify OTP
    @PostMapping("/verify-otp")
    public ResponseEntity<OtpVerificationResponse> verifyOtp(
        @RequestBody VerifyOtpRequest request
    ) {
        return ResponseEntity.ok(
            registrationService.verifyOtp(request)
        );
    }

    // STEP 3: Get verified student details
    @GetMapping("/verified-details")
    public ResponseEntity<VerifiedStudentResponse> getVerifiedStudent(
        @RequestHeader("Authorization") String authorization
    ) {
        String token = extractToken(authorization);

        return ResponseEntity.ok(
            registrationService.getVerifiedStudent(token)
        );
    }

    // STEP 4: Complete registration
    @PostMapping(
        value = "/register",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ApiMessageResponse> registerStudent(
        @RequestHeader("Authorization") String authorization,
        @RequestParam("photo") MultipartFile photo
    ) {
        String token = extractToken(authorization);

        return ResponseEntity.ok(
            registrationService.registerStudent(token, photo)
        );
    }

    private String extractToken(String authorization) {

        if (authorization == null ||
            !authorization.startsWith("Bearer ")) {

            throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.UNAUTHORIZED,
                "Bearer token is required."
            );
        }

        return authorization.substring(7).trim();
    }
}
