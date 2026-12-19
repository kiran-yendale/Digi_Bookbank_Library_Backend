
package com.jspm.ServicesImpl;

import com.jspm.Service.EmailOtpSender;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

@Service
public class EmailOtpSenderImpl implements EmailOtpSender {

    private static final Logger log =
        LoggerFactory.getLogger(EmailOtpSenderImpl.class);

    private static final String BREVO_EMAIL_API =
        "https://api.brevo.com/v3/smtp/email";

    private final RestTemplate restTemplate;

    @Value("${app.brevo.api-key}")
    private String apiKey;

    @Value("${app.brevo.sender-email}")
    private String senderEmail;

    @Value("${app.brevo.sender-name:SVML Library}")
    private String senderName;

    public EmailOtpSenderImpl() {

        SimpleClientHttpRequestFactory factory =
            new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(10000);
        factory.setReadTimeout(15000);

        this.restTemplate = new RestTemplate(factory);
    }

    @Override
    public void sendOtp(String recipientEmail, String otp) {

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                "Brevo API key is not configured."
            );
        }

        if (senderEmail == null || senderEmail.isBlank()) {
            throw new IllegalStateException(
                "Brevo sender email is not configured."
            );
        }

        log.info("Sending verification email using Brevo API.");

        String subject =
            "Digi Book Bank - Email Verification OTP";

        String textContent =
            "Hello,\n\n" +
            "Your Digi Book Bank email verification OTP is:\n\n" +
            otp + "\n\n" +
            "This OTP is valid for 5 minutes.\n" +
            "Do not share this OTP with anyone.\n\n" +
            "If you did not request this verification, " +
            "please ignore this email.\n\n" +
            "Regards,\n" +
            "SVML Library";

        Map<String, Object> sender = Map.of(
            "name", senderName,
            "email", senderEmail
        );

        Map<String, Object> recipient = Map.of(
            "email", recipientEmail
        );

        Map<String, Object> requestBody = Map.of(
            "sender", sender,
            "to", List.of(recipient),
            "subject", subject,
            "textContent", textContent
        );

        HttpHeaders headers = new HttpHeaders();

        headers.set("api-key", apiKey);
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));

        HttpEntity<Map<String, Object>> request =
            new HttpEntity<>(requestBody, headers);

        try {

            ResponseEntity<String> response =
                restTemplate.exchange(
                    BREVO_EMAIL_API,
                    HttpMethod.POST,
                    request,
                    String.class
                );

            log.info(
                "Brevo accepted the email request. HTTP status: {}",
                response.getStatusCode().value()
            );

        } catch (HttpStatusCodeException exception) {

            log.error(
                "Brevo API error. HTTP status: {}. Response: {}",
                exception.getStatusCode().value(),
                exception.getResponseBodyAsString()
            );

            throw new IllegalStateException(
                "Brevo rejected the email request."
            );

        } catch (ResourceAccessException exception) {

            log.error(
                "Could not connect to Brevo API.",
                exception
            );

            throw new IllegalStateException(
                "Unable to connect to the Brevo email service."
            );
        }
    }
}
