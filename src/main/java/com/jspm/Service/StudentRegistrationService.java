package com.jspm.Service;

import org.springframework.web.multipart.MultipartFile;

import com.jspm.RequestDTO.SendOtpRequest;
import com.jspm.RequestDTO.VerifyOtpRequest;
import com.jspm.ResponseDTO.ApiMessageResponse;
import com.jspm.ResponseDTO.OtpVerificationResponse;
import com.jspm.ResponseDTO.VerifiedStudentResponse;

public interface StudentRegistrationService {

    ApiMessageResponse sendOtp(SendOtpRequest request);

    OtpVerificationResponse verifyOtp(VerifyOtpRequest request);

    VerifiedStudentResponse getVerifiedStudent(String token);

    ApiMessageResponse registerStudent(
        String token,
        MultipartFile photo
    );
}