
package com.jspm.ServicesImpl;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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

import com.jspm.RequestDTO.StudentLookupRequest;
import com.jspm.RequestDTO.SendEmailOtpRequest;
import com.jspm.RequestDTO.VerifyEmailOtpRequest;

import com.jspm.ResponseDTO.StudentLookupResponse;
import com.jspm.ResponseDTO.ApiMessageResponse;
import com.jspm.ResponseDTO.OtpVerificationResponse;
import com.jspm.ResponseDTO.VerifiedStudentResponse;

import com.jspm.Service.EmailOtpSender;
import com.jspm.Service.StudentRegistrationService;

@Service
@Transactional(noRollbackFor = ResponseStatusException.class)
public class StudentRegistrationServiceImpl
        implements StudentRegistrationService {

    private static final Logger log =
        LoggerFactory.getLogger(StudentRegistrationServiceImpl.class);

    private static final int OTP_LENGTH = 6;
    private static final int MAX_OTP_ATTEMPTS = 5;
    private static final long MAX_PHOTO_SIZE = 5L * 1024 * 1024;

    private final StudentRepository studentRepository;
    private final OtpChallengeRepository otpRepository;
    private final RegistrationTokenRepository tokenRepository;
    private final StudentRegistrationRepository registrationRepository;
    private final EmailOtpSender emailOtpSender;

    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${app.registration.photo-dir:./uploads/student-photos}")
    private String photoDirectory;

    @Value("${app.registration.otp-expiry-minutes:5}")
    private long otpExpiryMinutes;

    @Value("${app.registration.otp-resend-seconds:60}")
    private long otpResendSeconds;

    @Value("${app.registration.token-expiry-minutes:10}")
    private long tokenExpiryMinutes;

    public StudentRegistrationServiceImpl(
            StudentRepository studentRepository,
            OtpChallengeRepository otpRepository,
            RegistrationTokenRepository tokenRepository,
            StudentRegistrationRepository registrationRepository,
            EmailOtpSender emailOtpSender) {

        this.studentRepository = studentRepository;
        this.otpRepository = otpRepository;
        this.tokenRepository = tokenRepository;
        this.registrationRepository = registrationRepository;
        this.emailOtpSender = emailOtpSender;
    }

    // ==========================================
    // COMMON VALIDATION AND SECURITY METHODS
    // ==========================================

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

    private String normalizeEmail(String email) {

        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Email address is required."
            );
        }

        String normalized =
            email.trim().toLowerCase(Locale.ROOT);

        String emailRegex =
            "^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@" +
            "[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?" +
            "(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?)+$";

        if (normalized.length() > 150 ||
                !normalized.matches(emailRegex)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Enter a valid email address."
            );
        }

        return normalized;
    }

    private String hashValue(String value) {

        try {

            MessageDigest digest =
                MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                value.getBytes(
                    java.nio.charset.StandardCharsets.UTF_8
                )
            );

            return HexFormat.of().formatHex(hash);

        } catch (Exception exception) {

            log.error("SHA-256 hashing operation failed.", exception);

            throw new IllegalStateException(
                "Security hashing operation failed."
            );
        }
    }

    private String generateOtp() {

        int number = secureRandom.nextInt(1_000_000);

        return String.format("%0" + OTP_LENGTH + "d", number);
    }

    private String generateRegistrationToken() {

        byte[] randomBytes = new byte[32];

        secureRandom.nextBytes(randomBytes);

        return HexFormat.of().formatHex(randomBytes);
    }

    private boolean hashesMatch(String first, String second) {

        if (first == null || second == null) {
            return false;
        }

        return MessageDigest.isEqual(
            first.getBytes(
                java.nio.charset.StandardCharsets.UTF_8
            ),
            second.getBytes(
                java.nio.charset.StandardCharsets.UTF_8
            )
        );
    }

    private StudentEntity findStudent(String mobile) {

        StudentEntity student =
            studentRepository.findByMobileNumber(mobile);

        if (student == null) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Your details are not available. Please visit the librarian."
            );
        }

        return student;
    }

    // ==========================================
    // STEP 1: LOOKUP STUDENT
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public StudentLookupResponse lookupStudent(
            StudentLookupRequest request) {

        String mobile =
            normalizeMobile(request.getMobileNumber());

        log.info("Student lookup started.");

        if (registrationRepository.existsByMobileNumber(mobile)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "You have already completed registration."
            );
        }

        StudentEntity student = findStudent(mobile);

        log.info("Student record found successfully.");

        return new StudentLookupResponse(
            student.getStudentName(),
            student.getMobileNumber(),
            student.getDepartment(),
            student.getStudentClass()
        );
    }

    // ==========================================
    // STEP 2: SEND EMAIL OTP USING BREVO
    // ==========================================

    @Override
    public ApiMessageResponse sendEmailOtp(
            SendEmailOtpRequest request) {

        String mobile =
            normalizeMobile(request.getMobileNumber());

        String email =
            normalizeEmail(request.getEmail());

        log.info("Email OTP process started.");

        StudentEntity student = findStudent(mobile);

        if (registrationRepository.existsByMobileNumber(mobile)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "You have already completed registration."
            );
        }

        LocalDateTime now = LocalDateTime.now();

        // Check resend cooldown only for an active challenge.
        otpRepository
            .findTopByMobileNumberOrderByCreatedAtDesc(mobile)
            .ifPresent(previous -> {

                LocalDateTime nextAllowed =
                    previous.getCreatedAt()
                        .plusSeconds(otpResendSeconds);

                if (previous.getExpiresAt().isAfter(now)
                        && nextAllowed.isAfter(now)) {

                    throw new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "Please wait before requesting another OTP."
                    );
                }
            });

        String otp = generateOtp();

        OtpChallengeEntity challenge =
            new OtpChallengeEntity();

        challenge.setMobileNumber(student.getMobileNumber());
        challenge.setEmail(email);
        challenge.setOtpHash(hashValue(otp));
        challenge.setCreatedAt(now);
        challenge.setExpiresAt(
            now.plusMinutes(otpExpiryMinutes)
        );
        challenge.setAttempts(0);
        challenge.setVerified(false);

        // Save OTP challenge before sending email.
        otpRepository.saveAndFlush(challenge);

        try {

            // Brevo API is called through EmailOtpSender.
            emailOtpSender.sendOtp(email, otp);

            log.info("Email OTP sent successfully through Brevo.");

        } catch (Exception exception) {

            log.error(
                "Email OTP delivery failed. Challenge invalidated.",
                exception
            );

            // Invalidate OTP if email delivery fails.
            challenge.setExpiresAt(now);

            otpRepository.save(challenge);

            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Unable to send email OTP. Please try again later."
            );
        }

        return new ApiMessageResponse(
            "Email verification OTP sent successfully."
        );
    }

    // ==========================================
    // STEP 3: VERIFY EMAIL OTP
    // ==========================================

    @Override
    public OtpVerificationResponse verifyEmailOtp(
            VerifyEmailOtpRequest request) {

        String mobile =
            normalizeMobile(request.getMobileNumber());

        String email =
            normalizeEmail(request.getEmail());

        String otp = request.getOtp();

        if (otp == null || !otp.matches("^\\d{6}$")) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Enter a valid 6-digit OTP."
            );
        }

        log.info("Email OTP verification started.");

        OtpChallengeEntity challenge =
            otpRepository
                .findTopByMobileNumberAndEmailOrderByCreatedAtDesc(
                    mobile,
                    email
                )
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Please request an OTP for this email address first."
                    )
                );

        LocalDateTime now = LocalDateTime.now();

        if (challenge.isVerified()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "This OTP has already been used."
            );
        }

        if (!challenge.getExpiresAt().isAfter(now)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "OTP expired. Please request a new OTP."
            );
        }

        if (challenge.getAttempts() >= MAX_OTP_ATTEMPTS) {
            throw new ResponseStatusException(
                HttpStatus.TOO_MANY_REQUESTS,
                "Maximum OTP attempts exceeded. Request a new OTP later."
            );
        }

        challenge.setAttempts(
            challenge.getAttempts() + 1
        );

        boolean validOtp = hashesMatch(
            challenge.getOtpHash(),
            hashValue(otp)
        );

        if (!validOtp) {

            otpRepository.save(challenge);

            log.warn("Invalid email OTP attempt.");

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid or expired OTP."
            );
        }

        challenge.setVerified(true);

        otpRepository.save(challenge);

        // Generate secure registration token.
        String rawToken = generateRegistrationToken();

        RegistrationTokenEntity token =
            new RegistrationTokenEntity();

        token.setMobileNumber(mobile);
        token.setEmail(email);
        token.setTokenHash(hashValue(rawToken));
        token.setExpiresAt(
            now.plusMinutes(tokenExpiryMinutes)
        );
        token.setUsed(false);

        tokenRepository.save(token);

        log.info(
            "Email verification successful. Registration token created."
        );

        return new OtpVerificationResponse(
            "Email verified successfully.",
            rawToken
        );
    }

    // ==========================================
    // COMMON: VALIDATE REGISTRATION TOKEN
    // ==========================================

    private RegistrationTokenEntity getValidToken(
            String rawToken) {

        if (rawToken == null || rawToken.isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Registration token is required."
            );
        }

        String tokenHash = hashValue(rawToken);

        RegistrationTokenEntity token =
            tokenRepository
                .findByTokenHashAndUsedFalseAndExpiresAtAfter(
                    tokenHash,
                    LocalDateTime.now()
                )
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid, expired or already used registration token."
                    )
                );

        return token;
    }

    // ==========================================
    // STEP 4: GET VERIFIED STUDENT DETAILS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public VerifiedStudentResponse getVerifiedStudent(
            String rawToken) {

        RegistrationTokenEntity token =
            getValidToken(rawToken);

        StudentEntity student =
            findStudent(token.getMobileNumber());

        log.info("Verified student details retrieved.");

        return new VerifiedStudentResponse(
            student.getStudentName(),
            student.getMobileNumber(),
            token.getEmail(),
            student.getDepartment(),
            student.getStudentClass()
        );
    }

    // ==========================================
    // SAVE STUDENT PHOTO
    // ==========================================

    private String savePhoto(MultipartFile photo) {

        if (photo == null || photo.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Student photo is required."
            );
        }

        if (photo.getSize() > MAX_PHOTO_SIZE) {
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
                Paths.get(photoDirectory)
                    .toAbsolutePath()
                    .normalize();

            Files.createDirectories(directory);

            String filename =
                UUID.randomUUID() + extension;

            Path destination =
                directory.resolve(filename).normalize();

            if (!destination.startsWith(directory)) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid photo destination."
                );
            }

            Files.copy(
                photo.getInputStream(),
                destination,
                StandardCopyOption.REPLACE_EXISTING
            );

            log.info("Student photo saved successfully.");

            return destination.toString();

        } catch (IOException exception) {

            log.error(
                "Student photo storage failed.",
                exception
            );

            throw new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Unable to save student photo."
            );
        }
    }

    // ==========================================
    // STEP 5: COMPLETE STUDENT REGISTRATION
    // ==========================================

    @Override
    public ApiMessageResponse registerStudent(
            String rawToken,
            MultipartFile photo) {

        RegistrationTokenEntity token =
            getValidToken(rawToken);

        String mobile = token.getMobileNumber();

        if (registrationRepository.existsByMobileNumber(mobile)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Student is already registered."
            );
        }

        StudentEntity student = findStudent(mobile);

        String savedPhoto = savePhoto(photo);

        try {

            StudentRegistrationEntity registration =
                new StudentRegistrationEntity();

            registration.setStudentName(
                student.getStudentName()
            );

            registration.setMobileNumber(
                student.getMobileNumber()
            );

            // Save the email address verified through OTP.
            registration.setEmail(
                token.getEmail()
            );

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

            registrationRepository.saveAndFlush(registration);

            // Make registration token single-use.
            token.setUsed(true);

            tokenRepository.save(token);

            log.info("Student registration completed successfully.");

            return new ApiMessageResponse(
                "Student registration completed successfully."
            );

        } catch (RuntimeException exception) {

            // Delete photo if database registration fails.
            try {

                Files.deleteIfExists(
                    Paths.get(savedPhoto)
                );

            } catch (IOException cleanupException) {

                log.error(
                    "Could not remove photo after registration failure.",
                    cleanupException
                );
            }

            throw exception;
        }
    }
}
