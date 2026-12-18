
package com.jspm.ServicesImpl;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import com.jspm.Service.Msg91Service;

@Service
public class Msg91ServiceImpl implements Msg91Service {

    private final RestTemplate restTemplate;

    @Value("${msg91.authkey}")
    private String authKey;

    @Value("${msg91.template-id}")
    private String templateId;

    private static final String SEND_URL =
        "https://control.msg91.com/api/v5/otp";

    private static final String VERIFY_URL =
        "https://control.msg91.com/api/v5/otp/verify";

    public Msg91ServiceImpl(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    private HttpHeaders headers() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("authkey", authKey);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    @Override
    public String sendOtp(String mobileNumber) {

        String internationalNumber = "91" + mobileNumber;

        String url = UriComponentsBuilder
            .fromUriString(SEND_URL)
            .queryParam("template_id", templateId)
            .queryParam("mobile", internationalNumber)
            .queryParam("otp_length", 6)
            .queryParam("otp_expiry", 5)
            .queryParam("realTimeResponse", 1)
            .build()
            .encode()
            .toUriString();

        HttpEntity<Void> request =
            new HttpEntity<>(headers());

        ResponseEntity<Map> response =
            restTemplate.exchange(
                url,
                HttpMethod.POST,
                request,
                Map.class
            );

        Map body = response.getBody();

        if (body == null ||
            !"success".equalsIgnoreCase(
                String.valueOf(body.get("type")))) {
            throw new RuntimeException("MSG91 failed to send OTP");
        }

        Object requestId = body.get("request_id");

        if (requestId == null) {
            throw new RuntimeException(
                "MSG91 did not return request ID"
            );
        }

        return requestId.toString();
    }

    @Override
    public boolean verifyOtp(String mobileNumber, String otp) {

        String internationalNumber = "91" + mobileNumber;

        String url = UriComponentsBuilder
            .fromUriString(VERIFY_URL)
            .queryParam("otp", otp)
            .queryParam("mobile", internationalNumber)
            .build()
            .encode()
            .toUriString();

        HttpEntity<Void> request =
            new HttpEntity<>(headers());

        ResponseEntity<Map> response =
            restTemplate.exchange(
                url,
                HttpMethod.GET,
                request,
                Map.class
            );

        Map body = response.getBody();

        return body != null &&
            "success".equalsIgnoreCase(
                String.valueOf(body.get("type"))
            );
    }
}
