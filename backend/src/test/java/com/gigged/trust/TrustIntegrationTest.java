package com.gigged.trust;

import com.gigged.testsupport.IsolatedPostgresIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "gigged.bootstrap-admin.email=trust-admin@example.test",
        "gigged.bootstrap-admin.password=trust-admin-private-password"
})
@AutoConfigureMockMvc
class TrustIntegrationTest extends IsolatedPostgresIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void onlyBookingHostCanReviewCompletedBookingOnceAndEditWithinWindow() throws Exception {
        String hostToken = register("HOST");
        String artistToken = register("ARTIST");
        String profileId = createProfile(artistToken);

        MvcResult bookingResult = mockMvc.perform(post("/api/host/bookings")
                        .header("Authorization", "Bearer " + hostToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"artistProfileId":"%s","eventDate":"%s","location":"Bengaluru","proposedPricePaise":500000}
                                """.formatted(profileId, LocalDate.now().plusDays(7))))
                .andExpect(status().isOk())
                .andReturn();
        String bookingId = objectMapper.readTree(bookingResult.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(put("/api/host/bookings/{id}/review", bookingId)
                        .header("Authorization", "Bearer " + hostToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5,\"comment\":\"Excellent performance.\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BOOKING_NOT_COMPLETED"));

        mockMvc.perform(patch("/api/artist/bookings/{id}", bookingId)
                        .header("Authorization", "Bearer " + artistToken)
                        .param("status", "ACCEPTED"))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/host/bookings/{id}", bookingId)
                        .header("Authorization", "Bearer " + hostToken)
                        .param("status", "COMPLETED"))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/host/bookings/{id}/review", bookingId)
                        .header("Authorization", "Bearer " + hostToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5,\"comment\":\"Excellent performance.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rating").value(5));

        mockMvc.perform(put("/api/host/bookings/{id}/review", bookingId)
                        .header("Authorization", "Bearer " + hostToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":4,\"comment\":\"Updated review.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rating").value(4));

        mockMvc.perform(get("/api/artists/{profileId}/reviews", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewCount").value(1))
                .andExpect(jsonPath("$.averageRating").value(4.0));
    }

    @Test
    void adminCanResolveReportAndHideArtistProfile() throws Exception {
        String hostToken = register("HOST");
        String artistToken = register("ARTIST");
        String profileId = createProfile(artistToken);

        MvcResult reportResult = mockMvc.perform(post("/api/reports")
                        .header("Authorization", "Bearer " + hostToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"targetType":"ARTIST_PROFILE","targetId":"%s","reason":"Misleading profile."}
                                """.formatted(profileId)))
                .andExpect(status().isOk())
                .andReturn();
        String reportId = objectMapper.readTree(reportResult.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(patch("/api/admin/reports/{reportId}", reportId)
                        .header("Authorization", "Bearer " + adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\",\"resolutionNote\":\"Content hidden\",\"hideContent\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));

        mockMvc.perform(get("/api/artists/{profileId}", profileId))
                .andExpect(status().isNotFound());
    }

    private String adminToken() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"trust-admin@example.test","password":"trust-admin-private-password"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }

    private String register(String role) throws Exception {
        String email = "%s-%s@example.com".formatted(role.toLowerCase(), UUID.randomUUID());
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Test %s","email":"%s","password":"gigged-pass-123","role":"%s"}
                                """.formatted(role, email, role)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }

    private String createProfile(String token) throws Exception {
        MvcResult result = mockMvc.perform(put("/api/artists/me/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                          "username":"trust_artist",
                                  "displayName":"Trust Artist",
                                  "category":"Music",
                                  "city":"Bengaluru",
                                  "bio":"Available for live events.",
                                  "startingPricePaise":500000,
                                  "genres":["Jazz"],
                                  "instruments":["Voice"],
                                  "openToCollaboration":false
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode profile = objectMapper.readTree(result.getResponse().getContentAsString());
        return profile.get("id").asText();
    }
}
