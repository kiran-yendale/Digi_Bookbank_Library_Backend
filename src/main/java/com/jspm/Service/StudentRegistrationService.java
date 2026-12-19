
package com.jspm.Service;

import org.springframework.web.multipart.MultipartFile;

import com.jspm.RequestDTO.StudentLookupRequest;
import com.jspm.RequestDTO.SendEmailOtpRequest;
import com.jspm.RequestDTO.VerifyEmailOtpRequest;

import com.jspm.ResponseDTO.StudentLookupResponse;
import com.jspm.ResponseDTO.ApiMessageResponse;
import com.jspm.ResponseDTO.OtpVerificationResponse;
import com.jspm.ResponseDTO.VerifiedStudentResponse;

public interface StudentRegistrationService {

    StudentLookupResponse lookupStudent(
        StudentLookupRequest request
    );

    ApiMessageResponse sendEmailOtp(
        SendEmailOtpRequest request
    );

    OtpVerificationResponse verifyEmailOtp(
        VerifyEmailOtpRequest request
    );

    VerifiedStudentResponse getVerifiedStudent(
        String token
    );

    ApiMessageResponse registerStudent(
        String token,
        MultipartFile photo
    );
}
