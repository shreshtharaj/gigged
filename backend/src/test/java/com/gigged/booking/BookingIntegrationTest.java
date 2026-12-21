package com.gigged.booking;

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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class BookingIntegrationTest extends IsolatedPostgresIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void hostRequestCanBeDeclinedAndAcceptedBookingBlocksSameDate() throws Exception {
        String hostToken = register("HOST");
        String artistToken = register("ARTIST");
        String profileId = createProfile(artistToken);
        LocalDate date = LocalDate.now().plusDays(30);

        MvcResult firstResult = mockMvc.perform(post("/api/host/bookings")
                        .header("Authorization", "Bearer " + hostToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"artistProfileId":"%s","eventDate":"%s","location":"Bengaluru","proposedPricePaise":700000}
                                """.formatted(profileId, date)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REQUESTED"))
                .andReturn();
        String firstId = objectMapper.readTree(firstResult.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(patch("/api/artist/bookings/{id}", firstId)
                        .header("Authorization", "Bearer " + artistToken)
                        .param("status", "DECLINED")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Unavailable for this event.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DECLINED"));

        MvcResult secondResult = mockMvc.perform(post("/api/host/bookings")
                        .header("Authorization", "Bearer " + hostToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"artistProfileId":"%s","eventDate":"%s","location":"Mysuru","proposedPricePaise":800000}
                                """.formatted(profileId, date)))
                .andExpect(status().isOk())
                .andReturn();
        String secondId = objectMapper.readTree(secondResult.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(patch("/api/artist/bookings/{id}", secondId)
                        .header("Authorization", "Bearer " + artistToken)
                        .param("status", "ACCEPTED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        MvcResult thirdResult = mockMvc.perform(post("/api/host/bookings")
                        .header("Authorization", "Bearer " + hostToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"artistProfileId":"%s","eventDate":"%s","location":"Chennai","proposedPricePaise":900000}
                                """.formatted(profileId, date)))
                .andExpect(status().isOk())
                .andReturn();
        String thirdId = objectMapper.readTree(thirdResult.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(patch("/api/artist/bookings/{id}", thirdId)
                        .header("Authorization", "Bearer " + artistToken)
                        .param("status", "ACCEPTED"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DATE_CONFLICT"));
    }

    @Test
    void artistBlockedDateCannotBeRequestedAndAcceptedBookingCannotBeBlocked() throws Exception {
        String hostToken = register("HOST");
        String artistToken = register("ARTIST");
        String profileId = createProfile(artistToken);
        LocalDate blockedDate = LocalDate.now().plusDays(18);

        mockMvc.perform(post("/api/artist/availability")
                        .header("Authorization", "Bearer " + artistToken)
                        .param("date", blockedDate.toString()))
                .andExpect(status().isOk());

        MvcResult blockedRequest = mockMvc.perform(post("/api/host/bookings")
                        .header("Authorization", "Bearer " + hostToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"artistProfileId":"%s","eventDate":"%s","location":"Bengaluru","proposedPricePaise":700000}
                                """.formatted(profileId, blockedDate)))
                .andExpect(status().isOk())
                .andReturn();
        String blockedBookingId = objectMapper.readTree(blockedRequest.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(patch("/api/artist/bookings/{id}", blockedBookingId)
                        .header("Authorization", "Bearer " + artistToken)
                        .param("status", "ACCEPTED"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DATE_BLOCKED"));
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
        MvcResult result = mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/artists/me/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                          "username":"booking_artist",
                                  "displayName":"Booking Artist",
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
