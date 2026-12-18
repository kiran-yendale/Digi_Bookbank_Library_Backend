
package com.jspm.ResponseDTO;

public class KioskCodeResponseDTO {

    private String registrationCode;
    private String message;
    private int expiresInMinutes;

    public KioskCodeResponseDTO(
            String registrationCode,
            String message,
            int expiresInMinutes) {
        this.registrationCode = registrationCode;
        this.message = message;
        this.expiresInMinutes = expiresInMinutes;
    }

    public String getRegistrationCode() {
        return registrationCode;
    }

    public String getMessage() {
        return message;
    }

    public int getExpiresInMinutes() {
        return expiresInMinutes;
    }
}
