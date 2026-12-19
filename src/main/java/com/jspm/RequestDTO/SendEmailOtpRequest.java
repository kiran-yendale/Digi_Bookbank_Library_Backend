
package com.jspm.RequestDTO;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class SendEmailOtpRequest {

    @NotBlank(message = "Mobile number is required.")
    @Pattern(
        regexp = "^[6-9][0-9]{9}$",
        message = "Enter a valid mobile number."
    )
    private String mobileNumber;

    @NotBlank(message = "Email address is required.")
    @Email(message = "Enter a valid email address.")
    @Size(max = 150, message = "Email is too long.")
    private String email;

    public String getMobileNumber() {
        return mobileNumber;
    }

    public void setMobileNumber(String mobileNumber) {
        this.mobileNumber = mobileNumber;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
