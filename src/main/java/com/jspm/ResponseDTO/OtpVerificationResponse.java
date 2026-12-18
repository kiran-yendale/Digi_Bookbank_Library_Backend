package com.jspm.ResponseDTO;

public class OtpVerificationResponse {

    private String message;
    private String registrationToken;

    public OtpVerificationResponse(
        String message,
        String registrationToken
    ) {
        this.message = message;
        this.registrationToken = registrationToken;
    }

    public String getMessage() {
        return message;
    }

    public String getRegistrationToken() {
        return registrationToken;
    }
}