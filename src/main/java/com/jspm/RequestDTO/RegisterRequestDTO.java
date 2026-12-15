package com.jspm.RequestDTO;

import jakarta.validation.constraints.*;

public record RegisterRequestDTO(
        @NotBlank(message = "Full name is required") String fullName,
        @NotBlank(message = "Email is required") @Email(message = "Invalid email") String email,
        @NotBlank(message = "Password is required") @Size(min = 6, message = "Minimum 6 characters") String password,
        String phone) {}