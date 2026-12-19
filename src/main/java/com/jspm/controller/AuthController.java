package com.jspm.controller;

import com.jspm.RequestDTO.LoginRequestDTO;

import com.jspm.RequestDTO.RegisterRequestDTO;
import com.jspm.ResponseDTO.LibrarianResponseDTO;
import com.jspm.ResponseDTO.LoginResponseDTO;
import com.jspm.Service.AuthService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(@Valid @RequestBody LoginRequestDTO request) {
        log.info("Login attempt for email: {}", maskEmail(request.email()));
        long start = System.currentTimeMillis();

        try {
            LoginResponseDTO response = authService.login(request);
            log.info("Login successful for email: {}, role: {}, took {} ms",
                    maskEmail(request.email()), response.role(), System.currentTimeMillis() - start);
            return ResponseEntity.ok(response);
        } catch (RuntimeException ex) {
            log.warn("Login failed for email: {}, reason: {}", maskEmail(request.email()), ex.getMessage());
            throw ex;
        }
    }

    @PostMapping("/register")
    public ResponseEntity<LibrarianResponseDTO> register(@Valid @RequestBody RegisterRequestDTO request) {
        log.info("Registration request for email: {}", maskEmail(request.email()));

        try {
            LibrarianResponseDTO response = authService.register(request);
            log.info("Registration successful, librarian id: {}, email: {}",
                    response.id(), maskEmail(response.email()));
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (RuntimeException ex) {
            log.warn("Registration failed for email: {}, reason: {}", maskEmail(request.email()), ex.getMessage());
            throw ex;
        }
    }

    // "librarian@college.edu" -> "li****@college.edu"
    private String maskEmail(String email) {
        if (email == null || !email.contains("@")) {
            return "invalid-email";
        }
        int at = email.indexOf('@');
        String name = email.substring(0, at);
        String visible = name.length() <= 2 ? name : name.substring(0, 2);
        return visible + "****" + email.substring(at);
    }
}