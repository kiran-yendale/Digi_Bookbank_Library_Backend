
package com.jspm.ServicesImpl;

import java.io.IOException;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.jspm.Entity.OtpChallengeEntity;
import com.jspm.Entity.RegistrationTokenEntity;
import com.jspm.Entity.StudentEntity;
import com.jspm.Entity.StudentRegistrationEntity;

import com.jspm.Repository.OtpChallengeRepository;
import com.jspm.Repository.RegistrationTokenRepository;
import com.jspm.Repository.StudentRegistrationRepository;
import com.jspm.Repository.StudentRepository;

import com.jspm.RequestDTO.SendOtpRequest;
import com.jspm.RequestDTO.VerifyOtpRequest;

import com.jspm.ResponseDTO.ApiMessageResponse;
import com.jspm.ResponseDTO.OtpVerificationResponse;
import com.jspm.ResponseDTO.VerifiedStudentResponse;

import com.jspm.Service.Msg91Service;
import com.jspm.Service.StudentRegistrationService;
@Transactional(noRollbackFor =
ResponseStatusException.class)
@Service
public class StudentRegistrationServiceImpl
        implements StudentRegistrationService {

    private final StudentRepository studentRepository;
    private final OtpChallengeRepository otpRepository;
    private final RegistrationTokenRepository tokenRepository;
    private final StudentRegistrationRepository registrationRepository;
    private final Msg91Service msg91Service;

    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${app.registration.photo-dir:./uploads/student-photos}")
    private String photoDirectory;

    public StudentRegistrationServiceImpl(
        StudentRepository studentRepository,
        OtpChallengeRepository otpRepository,
        RegistrationTokenRepository tokenRepository,
        StudentRegistrationRepository registrationRepository,
        Msg91Service msg91Service
    ) {
        this.studentRepository = studentRepository;
        this.otpRepository = otpRepository;
        this.tokenRepository = tokenRepository;
        this.registrationRepository = registrationRepository;
        this.msg91Service = msg91Service;
    }

    // Generate SHA-256 token hash
    private String hashToken(String token) {
        try {
            MessageDigest digest =
                MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                token.getBytes(java.nio.charset.StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (Exception e) {
            throw new RuntimeException("Token hashing failed", e);
        }
    }

    // Validate Indian mobile number
    private String normalizeMobile(String mobile) {

        if (mobile == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Mobile number is required."
            );
        }

        String number = mobile.trim();

        if (!number.matches("^[6-9][0-9]{9}$")) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Enter a valid 10-digit mobile number."
            );
        }

        return number;
    }

    // STEP 1: Send OTP
    @Override
    @Transactional
    public ApiMessageResponse sendOtp(SendOtpRequest request) {

        String mobile =
            normalizeMobile(request.getMobileNumber());

        StudentEntity student =
            studentRepository.findByMobileNumber(mobile);

        if (student == null) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Your details are not available. Please visit the librarian."
            );
        }

        if (registrationRepository.existsByMobileNumber(mobile)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "You have already completed registration."
            );
        }

        LocalDateTime now = LocalDateTime.now();

        // 60-second resend cooldown
        otpRepository
            .findTopByMobileNumberOrderByCreatedAtDesc(mobile)
            .ifPresent(previous -> {
                if (previous.getCreatedAt()
                    .plusSeconds(60).isAfter(now)) {

                    throw new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "Please wait 60 seconds before requesting another OTP."
                    );
                }
            });

        // Call MSG91
        String requestId;

        try {
            requestId = msg91Service.sendOtp(mobile);
        } catch (Exception e) {
            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Unable to send OTP. Please try again later."
            );
        }

        OtpChallengeEntity challenge =
            new OtpChallengeEntity();

        challenge.setMobileNumber(mobile);
        challenge.setMsg91RequestId(requestId);
        challenge.setCreatedAt(now);
        challenge.setExpiresAt(now.plusMinutes(5));
        challenge.setAttempts(0);
        challenge.setVerified(false);

        otpRepository.save(challenge);

        return new ApiMessageResponse(
            "OTP sent successfully."
        );
    }

    // STEP 2: Verify OTP
    @Override
    @Transactional
    public OtpVerificationResponse verifyOtp(
        VerifyOtpRequest request
    ) {

        String mobile =
            normalizeMobile(request.getMobileNumber());

        String otp = request.getOtp();

        if (otp == null || !otp.matches("^\\d{6}$")) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Enter a valid 6-digit OTP."
            );
        }

        OtpChallengeEntity challenge =
            otpRepository
                .findTopByMobileNumberOrderByCreatedAtDesc(mobile)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Please request an OTP first."
                    )
                );

        LocalDateTime now = LocalDateTime.now();

        if (challenge.isVerified()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "This OTP has already been used."
            );
        }

        if (challenge.getExpiresAt().isBefore(now)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "OTP expired. Please request a new OTP."
            );
        }

        if (challenge.getAttempts() >= 5) {
            throw new ResponseStatusException(
                HttpStatus.TOO_MANY_REQUESTS,
                "Maximum OTP attempts exceeded."
            );
        }

        challenge.setAttempts(
            challenge.getAttempts() + 1
        );

        boolean verified;

        try {
            verified = msg91Service.verifyOtp(mobile, otp);
        } catch (Exception e) {
            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Unable to verify OTP. Please try again."
            );
        }

        if (!verified) {
            otpRepository.save(challenge);

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid or expired OTP."
            );
        }

        challenge.setVerified(true);
        otpRepository.save(challenge);

        // Create random, single-use registration token
        String registrationToken =
            UUID.randomUUID().toString();

        RegistrationTokenEntity token =
            new RegistrationTokenEntity();

        token.setMobileNumber(mobile);
        token.setTokenHash(hashToken(registrationToken));
        token.setExpiresAt(now.plusMinutes(10));
        token.setUsed(false);

        tokenRepository.save(token);

        return new OtpVerificationResponse(
            "Mobile number verified successfully.",
            registrationToken
        );
    }

    // Validate registration token
    private RegistrationTokenEntity getValidToken(
        String rawToken
    ) {

        if (rawToken == null || rawToken.isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Registration token is required."
            );
        }

        String tokenHash = hashToken(rawToken);

        RegistrationTokenEntity token =
            tokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid registration token."
                    )
                );

        if (token.isUsed() ||
            token.getExpiresAt().isBefore(LocalDateTime.now())) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Registration token expired or already used."
            );
        }

        return token;
    }

    // STEP 3: Get verified student details
    @Override
    @Transactional(readOnly = true)
    public VerifiedStudentResponse getVerifiedStudent(
        String rawToken
    ) {

        RegistrationTokenEntity token =
            getValidToken(rawToken);

        StudentEntity student =
            studentRepository.findByMobileNumber(
                token.getMobileNumber()
            );

        if (student == null) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Student record not found."
            );
        }

        return new VerifiedStudentResponse(
            student.getStudentName(),
            student.getMobileNumber(),
            student.getEmail(),
            student.getDepartment(),
            student.getStudentClass()
        );
    }

    // STEP 4: Save student photo
    private String savePhoto(MultipartFile photo) {

        if (photo == null || photo.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Student photo is required."
            );
        }

        if (photo.getSize() > 5 * 1024 * 1024) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Photo must not exceed 5 MB."
            );
        }

        String contentType = photo.getContentType();

        String extension;

        if ("image/jpeg".equalsIgnoreCase(contentType)) {
            extension = ".jpg";
        } else if ("image/png".equalsIgnoreCase(contentType)) {
            extension = ".png";
        } else if ("image/webp".equalsIgnoreCase(contentType)) {
            extension = ".webp";
        } else {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Only JPG, PNG and WEBP photos are allowed."
            );
        }

        try {
            Path directory =
                Paths.get(photoDirectory).toAbsolutePath().normalize();

            Files.createDirectories(directory);

            String filename =
                UUID.randomUUID() + extension;

            Path destination =
                directory.resolve(filename).normalize();

            if (!destination.startsWith(directory)) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid photo filename."
                );
            }

            Files.copy(
                photo.getInputStream(),
                destination,
                StandardCopyOption.REPLACE_EXISTING
            );

            return destination.toString();

        } catch (IOException e) {
            throw new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Unable to save student photo."
            );
        }
    }

    // STEP 5: Complete registration
    @Override
    @Transactional
    public ApiMessageResponse registerStudent(
        String rawToken,
        MultipartFile photo
    ) {

        RegistrationTokenEntity token =
            getValidToken(rawToken);

        String mobile = token.getMobileNumber();

        if (registrationRepository.existsByMobileNumber(mobile)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Student is already registered."
            );
        }

        StudentEntity student =
            studentRepository.findByMobileNumber(mobile);

        if (student == null) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Student record not found."
            );
        }

        String savedPhoto = savePhoto(photo);

        StudentRegistrationEntity registration =
            new StudentRegistrationEntity();

        registration.setStudentName(
            student.getStudentName()
        );

        registration.setMobileNumber(
            student.getMobileNumber()
        );

        registration.setEmail(student.getEmail());

        registration.setDepartment(
            student.getDepartment()
        );

        registration.setStudentClass(
            student.getStudentClass()
        );

        registration.setPhotoPath(savedPhoto);

        registration.setRegisteredAt(
            LocalDateTime.now()
        );

        registrationRepository.save(registration);

        // Token cannot be used again
        token.setUsed(true);
        tokenRepository.save(token);

        return new ApiMessageResponse(
            "Student registration completed successfully."
        );
    }
}
