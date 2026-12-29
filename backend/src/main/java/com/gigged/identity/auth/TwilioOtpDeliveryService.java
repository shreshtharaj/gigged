package com.gigged.identity.auth;

import com.gigged.common.error.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;

@Component
public class TwilioOtpDeliveryService implements SmsOtpDeliveryService {
    private final RestClient restClient;
    private final String accountSid;
    private final String authToken;
    private final String verifyServiceSid;

    public TwilioOtpDeliveryService(
            RestClient.Builder restClientBuilder,
            @Value("${gigged.otp.twilio.account-sid:}") String accountSid,
            @Value("${gigged.otp.twilio.auth-token:}") String authToken,
            @Value("${gigged.otp.twilio.verify-service-sid:}") String verifyServiceSid
    ) {
        this.restClient = restClientBuilder.baseUrl("https://verify.twilio.com/v2").build();
        this.accountSid = accountSid;
        this.authToken = authToken;
        this.verifyServiceSid = verifyServiceSid;
    }

    public void startVerification(String phoneNumber) {
        request(phoneNumber, null, false);
    }

    public boolean verifyCode(String phoneNumber, String code) {
        return request(phoneNumber, code, true);
    }

    private boolean request(String phoneNumber, String code, boolean check) {
        if (accountSid.isBlank() || authToken.isBlank() || verifyServiceSid.isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "OTP_DELIVERY_NOT_CONFIGURED", "SMS verification is not configured. Please contact support.");
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("To", phoneNumber);
        if (check) form.add("Code", code);
        else form.add("Channel", "sms");

        String path = "/Services/" + UriUtils.encodePathSegment(verifyServiceSid, StandardCharsets.UTF_8)
                + (check ? "/VerificationCheck" : "/Verifications");
        try {
            TwilioResponse response = restClient.post()
                    .uri(path)
                    .headers(headers -> headers.setBasicAuth(accountSid, authToken))
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(TwilioResponse.class);
            return check && response != null && "approved".equalsIgnoreCase(response.status());
        } catch (RestClientResponseException exception) {
            if (check && exception.getStatusCode().is4xxClientError()) return false;
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "OTP_DELIVERY_FAILED", "SMS verification is temporarily unavailable. Please try again later.");
        }
    }

    private record TwilioResponse(String status) {
    }
}
