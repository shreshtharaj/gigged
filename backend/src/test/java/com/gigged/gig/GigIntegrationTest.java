package com.gigged.gig;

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

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class GigIntegrationTest extends IsolatedPostgresIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void hostCanPublishGigAndArtistCanApplyOnce() throws Exception {
        String hostToken = register("HOST");
        String artistToken = register("ARTIST");
        String otherArtistToken = register("ARTIST");
        createArtistProfile(artistToken);

        String city = "GigCity-" + UUID.randomUUID();
        MvcResult gigResult = mockMvc.perform(post("/api/host/gigs")
                        .header("Authorization", "Bearer " + hostToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(gigJson("Test Wedding", city)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.performanceDurationMinutes", is(75)))
                .andExpect(jsonPath("$.venueDetails", is("Outdoor courtyard")))
                .andExpect(jsonPath("$.equipmentNotes", is("Host provides PA")))
                .andExpect(jsonPath("$.paymentTerms", is("50% after confirmation")))
                .andExpect(jsonPath("$.responseDeadline", is(LocalDate.now().plusDays(14).toString())))
                .andReturn();
        JsonNode gig = objectMapper.readTree(gigResult.getResponse().getContentAsString());
        String gigId = gig.get("id").asText();

        mockMvc.perform(get("/api/gigs")
                        .param("city", city)
                        .param("budgetMinPaise", "750000")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id", is(gigId)));
        mockMvc.perform(get("/api/gigs")
                        .param("city", city)
                        .param("budgetMinPaise", "900000")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());

        MvcResult applicationResult = mockMvc.perform(post("/api/gigs/{gigId}/applications", gigId)
                        .header("Authorization", "Bearer " + artistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quotedPricePaise\":500000,\"note\":\"Available for the date.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("PENDING")))
                .andReturn();
        JsonNode application = objectMapper.readTree(applicationResult.getResponse().getContentAsString());

        mockMvc.perform(get("/api/artist/applications")
                        .header("Authorization", "Bearer " + artistToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].gig.id", is(gigId)))
                .andExpect(jsonPath("$[0].quotedPricePaise", is(500000)))
                .andExpect(jsonPath("$[0].note", is("Available for the date.")));

        mockMvc.perform(get("/api/artist/applications")
                        .header("Authorization", "Bearer " + otherArtistToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        mockMvc.perform(post("/api/gigs/{gigId}/applications", gigId)
                        .header("Authorization", "Bearer " + artistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code", is("DUPLICATE_APPLICATION")));

        mockMvc.perform(delete("/api/gigs/{gigId}/applications/{applicationId}", gigId, application.get("id").asText())
                        .header("Authorization", "Bearer " + artistToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/artist/applications")
                        .header("Authorization", "Bearer " + artistToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status", is("WITHDRAWN")));

        mockMvc.perform(get("/api/host/gigs/{gigId}/applications", gigId)
                        .header("Authorization", "Bearer " + hostToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status", is("WITHDRAWN")));
    }

    @Test
    void gigWritesRequireHostOwnership() throws Exception {
        String hostToken = register("HOST");
        String otherHostToken = register("HOST");
        String artistToken = register("ARTIST");

        MvcResult gigResult = mockMvc.perform(post("/api/host/gigs")
                        .header("Authorization", "Bearer " + hostToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(gigJson("Owner Gig", "Mysuru")))
                .andExpect(status().isOk())
                .andReturn();
        String gigId = objectMapper.readTree(gigResult.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/host/gigs/{gigId}/close", gigId)
                        .header("Authorization", "Bearer " + otherHostToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code", is("NOT_GIG_OWNER")));

        mockMvc.perform(post("/api/host/gigs")
                        .header("Authorization", "Bearer " + artistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(gigJson("Wrong Role", "Mysuru")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/gigs/{gigId}", gigId))
                .andExpect(status().isOk());
    }

    @Test
    void hostCannotSetResponseDeadlineAfterEventDate() throws Exception {
        String hostToken = register("HOST");

        mockMvc.perform(post("/api/host/gigs")
                        .header("Authorization", "Bearer " + hostToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(gigJson("Deadline Gig", "Deadline City", LocalDate.now().plusDays(31))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("INVALID_RESPONSE_DEADLINE")));
    }

    @Test
    void acceptingApplicationCreatesOneBookingAndPreventsAnotherAcceptance() throws Exception {
        String hostToken = register("HOST");
        String artistToken = register("ARTIST");
        String otherArtistToken = register("ARTIST");
        createArtistProfile(artistToken);
        createArtistProfile(otherArtistToken);

        String city = "AcceptedGig-" + UUID.randomUUID();
        MvcResult gigResult = mockMvc.perform(post("/api/host/gigs")
                        .header("Authorization", "Bearer " + hostToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(gigJson("Accepted gig", city)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode gig = objectMapper.readTree(gigResult.getResponse().getContentAsString());
        String gigId = gig.get("id").asText();
        String eventDate = gig.get("eventDate").asText();

        String firstApplicationId = apply(gigId, artistToken);
        String secondApplicationId = apply(gigId, otherArtistToken);

        mockMvc.perform(patch("/api/host/gigs/{gigId}/applications/{applicationId}", gigId, firstApplicationId)
                        .header("Authorization", "Bearer " + hostToken)
                        .param("decision", "ACCEPTED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("ACCEPTED")));

        mockMvc.perform(get("/api/host/bookings")
                        .header("Authorization", "Bearer " + hostToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].artistProfileId").isNotEmpty())
                .andExpect(jsonPath("$[0].eventDate").value(eventDate))
                .andExpect(jsonPath("$[0].location").value(city))
                .andExpect(jsonPath("$[0].status").value("REQUESTED"));

        mockMvc.perform(patch("/api/host/gigs/{gigId}/applications/{applicationId}", gigId, secondApplicationId)
                        .header("Authorization", "Bearer " + hostToken)
                        .param("decision", "ACCEPTED"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code", is("GIG_NOT_OPEN")));
    }

    private String apply(String gigId, String artistToken) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/gigs/{gigId}/applications", gigId)
                        .header("Authorization", "Bearer " + artistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quotedPricePaise\":500000,\"note\":\"Available.\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
    }

    private String register(String role) throws Exception {
        String email = "%s-%s@example.com".formatted(role.toLowerCase(), UUID.randomUUID());
        MvcResult result = mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Test %s","email":"%s","password":"gigged-pass-123","role":"%s"}
                                """.formatted(role, email, role)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }

    private void createArtistProfile(String token) throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/artists/me/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                          "username":"gig_applicant",
                                  "displayName":"Gig Applicant",
                                  "category":"Music",
                                  "city":"Bengaluru",
                                  "bio":"Available for live events.",
                                  "startingPricePaise":500000,
                                  "genres":["Jazz"],
                                  "instruments":["Voice"],
                                  "openToCollaboration":false
                                }
                                """))
                .andExpect(status().isOk());
    }

    private String gigJson(String title, String city) {
        return gigJson(title, city, LocalDate.now().plusDays(14));
    }

    private String gigJson(String title, String city, LocalDate responseDeadline) {
        return """
                {
                  "title":"%s",
                  "eventType":"Wedding",
                  "category":"Music",
                  "eventDate":"%s",
                  "city":"%s",
                  "description":"A live performance for a private celebration.",
                  "performanceDurationMinutes":75,
                  "venueDetails":"Outdoor courtyard",
                  "equipmentNotes":"Host provides PA",
                  "paymentTerms":"50%% after confirmation",
                  "responseDeadline":"%s",
                  "budgetMinPaise":400000,
                  "budgetMaxPaise":800000
                }
                """.formatted(title, LocalDate.now().plusDays(30), city, responseDeadline);
    }
}
