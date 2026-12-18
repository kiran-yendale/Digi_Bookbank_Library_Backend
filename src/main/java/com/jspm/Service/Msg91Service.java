package com.jspm.Service;

public interface Msg91Service {

    String sendOtp(String mobileNumber);

    boolean verifyOtp(String mobileNumber, String otp);
}