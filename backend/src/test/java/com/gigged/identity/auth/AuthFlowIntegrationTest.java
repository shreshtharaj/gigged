package com.gigged.identity.auth;

import com.gigged.testsupport.AuthRegistrationTestSupport;
import com.gigged.testsupport.IsolatedPostgresIntegrationTest;
import com.gigged.testsupport.TestOtpDeliveryConfiguration;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthFlowIntegrationTest extends IsolatedPostgresIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void registrationRequiresOtpBeforeReturningBearerToken() throws Exception {
        MvcResult challengeResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Mira Host",
                                "email", "mira-" + UUID.randomUUID() + "@example.com",
                                "password", "gigged-pass-123",
                                "role", "HOST",
                                "channel", "EMAIL"
                        ))))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.purpose", is("REGISTER")))
                .andReturn();
        JsonNode challenge = objectMapper.readTree(challengeResult.getResponse().getContentAsString());
        org.junit.jupiter.api.Assertions.assertNull(challenge.get("accessToken"));

        JsonNode registered = verifyEmailChallenge(challenge.get("verificationId").asText());
        org.junit.jupiter.api.Assertions.assertNotNull(registered.get("accessToken"));
        org.junit.jupiter.api.Assertions.assertEquals("HOST", registered.get("user").get("role").asText());
    }

    @Test
    void registrationRejectsAdminRoleAndInvalidFields() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Admin","email":"admin@example.com","password":"gigged-pass-123","role":"ADMIN","channel":"EMAIL"}
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","email":"not-an-email","password":"short","role":"ARTIST","channel":"EMAIL"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void loginReturnsInvalidCredentialsErrorForUnknownAccount() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"missing-%s@example.com","password":"wrong-password"}
                                """.formatted(System.nanoTime())))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code", is("INVALID_CREDENTIALS")))
                .andExpect(jsonPath("$.message", is("Email or password is incorrect.")));
    }

    @Test
    void duplicateEmailIsRejectedCaseInsensitively() throws Exception {
        String email = "dupe-" + UUID.randomUUID() + "@example.com";
        AuthRegistrationTestSupport.registerAndVerify(mockMvc, objectMapper, "Artist", email, "gigged-pass-123", "ARTIST");
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Duplicate",
                                "email", email.toUpperCase(),
                                "password", "gigged-pass-123",
                                "role", "ARTIST",
                                "channel", "EMAIL"
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code", is("ACCOUNT_EXISTS")));
    }

    @Test
    void loginSupportsPasswordAndEmailOtpAndLogoutRevokesToken() throws Exception {
        String email = "host-" + UUID.randomUUID() + "@example.com";
        JsonNode registered = AuthRegistrationTestSupport.registerAndVerify(
                mockMvc, objectMapper, "Host", email, "gigged-pass-123", "HOST"
        );
        String token = registered.get("accessToken").asText();

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email.toUpperCase(),
                                "password", "gigged-pass-123"
                        ))))
                .andExpect(status().isOk());

        MvcResult otpChallengeResult = mockMvc.perform(post("/api/auth/otp/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("channel", "EMAIL", "identifier", email))))
                .andExpect(status().isAccepted())
                .andReturn();
        JsonNode otpChallenge = objectMapper.readTree(otpChallengeResult.getResponse().getContentAsString());
        JsonNode otpLogin = verifyEmailChallenge(otpChallenge.get("verificationId").asText());
        org.junit.jupiter.api.Assertions.assertNotNull(otpLogin.get("accessToken"));

        mockMvc.perform(get("/api/artist/area").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/host/area").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role", is("HOST")));
        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void signupAndLoginSupportVerifiedPhoneOtp() throws Exception {
        String email = "phone-" + UUID.randomUUID() + "@example.com";
        String phone = "+1415555" + String.format("%04d", UUID.randomUUID().hashCode() & 0x7fff);
        MvcResult registration = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Phone User",
                                "email", email,
                                "phoneNumber", phone,
                                "password", "gigged-pass-123",
                                "role", "ARTIST",
                                "channel", "SMS"
                        ))))
                .andExpect(status().isAccepted())
                .andReturn();
        String verificationId = objectMapper.readTree(registration.getResponse().getContentAsString())
                .get("verificationId").asText();
        mockMvc.perform(post("/api/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("verificationId", verificationId, "code", "123456"))))
                .andExpect(status().isOk());

        MvcResult loginChallenge = mockMvc.perform(post("/api/auth/otp/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("channel", "SMS", "identifier", phone))))
                .andExpect(status().isAccepted())
                .andReturn();
        String loginVerificationId = objectMapper.readTree(loginChallenge.getResponse().getContentAsString())
                .get("verificationId").asText();
        mockMvc.perform(post("/api/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("verificationId", loginVerificationId, "code", "123456"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.email", is(email)));
    }

    @Test
    void invalidOtpCannotBeReusedAfterAttemptLimit() throws Exception {
        MvcResult registration = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Attempt User",
                                "email", "attempt-" + UUID.randomUUID() + "@example.com",
                                "password", "gigged-pass-123",
                                "role", "HOST",
                                "channel", "EMAIL"
                        ))))
                .andExpect(status().isAccepted())
                .andReturn();
        String verificationId = objectMapper.readTree(registration.getResponse().getContentAsString())
                .get("verificationId").asText();
        for (int attempt = 0; attempt < 5; attempt++) {
            mockMvc.perform(post("/api/auth/otp/verify")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("verificationId", verificationId, "code", "000000"))))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code", is("INVALID_OTP")));
        }
        mockMvc.perform(post("/api/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "verificationId", verificationId,
                                "code", TestOtpDeliveryConfiguration.LAST_EMAIL_CODE.get()
                        ))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointRejectsAnonymousRequest() throws Exception {
        mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    private JsonNode verifyEmailChallenge(String verificationId) throws Exception {
        return objectMapper.readTree(mockMvc.perform(post("/api/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "verificationId", verificationId,
                                "code", TestOtpDeliveryConfiguration.LAST_EMAIL_CODE.get()
                        ))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
    }
}
