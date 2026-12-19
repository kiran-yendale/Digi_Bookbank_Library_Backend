
package com.jspm.ServicesImpl;

import com.jspm.Service.EmailOtpSender;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailOtpSenderImpl implements EmailOtpSender {

    private static final Logger log =
        LoggerFactory.getLogger(EmailOtpSenderImpl.class);

    private final JavaMailSender mailSender;

    @Value("${app.email.from:${spring.mail.username}}")
    private String fromEmail;

    public EmailOtpSenderImpl(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public void sendOtp(String recipientEmail, String otp) {

        log.info("Preparing student email verification message.");

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(fromEmail);
        message.setTo(recipientEmail);

        message.setSubject(
            "Digi Book Bank - Email Verification OTP"
        );

        message.setText(
            "Hello,\n\n" +
            "Your Digi Book Bank email verification OTP is:\n\n" +
            otp + "\n\n" +
            "This OTP is valid for 5 minutes.\n" +
            "Do not share this OTP with anyone.\n\n" +
            "If you did not request this verification, " +
            "please ignore this email.\n\n" +
            "Regards,\n" +
            "Digi Book Bank"
        );

        try {

            mailSender.send(message);

            log.info(
                "Student verification email sent successfully."
            );

        } catch (MailException exception) {

            log.error(
                "Failed to send student verification email.",
                exception
            );

            throw exception;
        }
    }
}
