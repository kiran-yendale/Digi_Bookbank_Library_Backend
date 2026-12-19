
package com.jspm.ResponseDTO;

public class OtpVerificationResponse {

    private String message;
    private String registrationToken;

    public OtpVerificationResponse() {
    }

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

    public void setMessage(String message) {
        this.message = message;
    }

    public String getRegistrationToken() {
        return registrationToken;
    }

    public void setRegistrationToken(String registrationToken) {
        this.registrationToken = registrationToken;
    }
}
