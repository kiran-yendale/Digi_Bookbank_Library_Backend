
package com.jspm.controller;

import com.jspm.RequestDTO.KioskRegistrationRequestDTO;
import com.jspm.ResponseDTO.KioskCodeResponseDTO;
import com.jspm.ResponseDTO.KioskDeviceResponseDTO;
import com.jspm.Service.KioskRegistrationService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/kiosk")
@CrossOrigin
public class KioskRegistrationController {

    private final KioskRegistrationService kioskService;

    public KioskRegistrationController(
            KioskRegistrationService kioskService) {
        this.kioskService = kioskService;
    }

    // Librarian generates registration code
    @PostMapping("/registration-code")
    public ResponseEntity<?> generateCode(
            Authentication authentication) {

        try {
            if (authentication == null ||
                    !authentication.isAuthenticated()) {
                return ResponseEntity.status(401)
                        .body("Librarian authentication required");
            }

            KioskCodeResponseDTO response =
                    kioskService.generateRegistrationCode(
                            authentication.getName());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body("Unable to generate registration code");
        }
    }

    // Laptop registers itself using the code
    @PostMapping("/register")
    public ResponseEntity<?> registerDevice(
            @RequestBody KioskRegistrationRequestDTO request) {

        try {
            KioskDeviceResponseDTO response =
                    kioskService.registerDevice(request);

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());

        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body("Device registration failed");
        }
    }
}
