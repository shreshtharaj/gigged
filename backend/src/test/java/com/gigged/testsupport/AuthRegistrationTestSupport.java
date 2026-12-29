package com.gigged.testsupport;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public final class AuthRegistrationTestSupport {
    private AuthRegistrationTestSupport() {
    }

    public static JsonNode registerAndVerify(
            MockMvc mockMvc,
            ObjectMapper objectMapper,
            String name,
            String email,
            String password,
            String role
    ) throws Exception {
        MvcResult challengeResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", name,
                                "email", email,
                                "password", password,
                                "role", role,
                                "channel", "EMAIL"
                        ))))
                .andExpect(status().isAccepted())
                .andReturn();
        JsonNode challenge = objectMapper.readTree(challengeResult.getResponse().getContentAsString());
        String code = TestOtpDeliveryConfiguration.LAST_EMAIL_CODE.get();
        if (code == null) throw new IllegalStateException("The test OTP sender did not receive an email code.");

        MvcResult verificationResult = mockMvc.perform(post("/api/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "verificationId", challenge.get("verificationId").asText(),
                                "code", code
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(verificationResult.getResponse().getContentAsString());
    }
}
