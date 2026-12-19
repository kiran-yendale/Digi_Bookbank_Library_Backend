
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
import org.springframework.web.client.RestClientException;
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

    @Value("${app.brevo.api-key:}")
    private String apiKey;

    @Value("${app.brevo.sender-email:}")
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

        // Clean configuration values
        String cleanApiKey =
                apiKey == null ? "" : apiKey.trim();

        String cleanSenderEmail =
                senderEmail == null ? "" : senderEmail.trim();

        String cleanSenderName =
                senderName == null ? "SVML Library" : senderName.trim();

        String cleanRecipientEmail =
                recipientEmail == null ? "" : recipientEmail.trim();

        // Validate configuration
        if (cleanApiKey.isBlank()) {
            log.error("Brevo API key is missing.");
            throw new IllegalStateException(
                    "Brevo API key is not configured."
            );
        }

        if (cleanSenderEmail.isBlank()) {
            log.error("Brevo sender email is missing.");
            throw new IllegalStateException(
                    "Brevo sender email is not configured."
            );
        }

        if (cleanRecipientEmail.isBlank()) {
            throw new IllegalArgumentException(
                    "Recipient email is required."
            );
        }

        log.info("Sending verification email using Brevo API.");
        log.info("Brevo API key configured: true");
        log.info("Brevo API key length: {}", cleanApiKey.length());
        log.info("Brevo sender email configured: true");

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
                "name", cleanSenderName,
                "email", cleanSenderEmail
        );

        Map<String, Object> recipient = Map.of(
                "email", cleanRecipientEmail
        );

        Map<String, Object> requestBody = Map.of(
                "sender", sender,
                "to", List.of(recipient),
                "subject", subject,
                "textContent", textContent
        );

        HttpHeaders headers = new HttpHeaders();

        headers.set("api-key", cleanApiKey);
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

            int status =
                    exception.getStatusCode().value();

            String responseBody =
                    exception.getResponseBodyAsString();

            if (responseBody == null || responseBody.isBlank()) {
                responseBody = "Brevo returned an empty response body.";
            }

            log.error(
                    "Brevo API rejected the request. HTTP status: {}",
                    status
            );

            log.error(
                    "Brevo response: {}",
                    responseBody
            );

            if (status == 401) {

                log.error(
                        "Brevo returned 401 Unauthorized. " +
                        "Check API key validity and Brevo " +
                        "Settings > Security > Authorized IPs. " +
                        "Render outbound IP may be blocked."
                );

                throw new IllegalStateException(
                        "Brevo authorization failed. " +
                        "Check API key and authorized IP settings."
                );
            }

            if (status == 403) {

                log.error(
                        "Brevo returned 403 Forbidden. " +
                        "Check API key permissions and account restrictions."
                );

                throw new IllegalStateException(
                        "Brevo rejected the request due to access restrictions."
                );
            }

            throw new IllegalStateException(
                    "Brevo rejected the email request. HTTP " + status
            );

        } catch (ResourceAccessException exception) {

            log.error(
                    "Connection or timeout error while connecting to Brevo.",
                    exception
            );

            throw new IllegalStateException(
                    "Unable to connect to the Brevo email service."
            );

        } catch (RestClientException exception) {

            log.error(
                    "Unexpected error while communicating with Brevo.",
                    exception
            );

            throw new IllegalStateException(
                    "Brevo email service communication failed."
            );
        }
    }
}
