package com.gigged.inquiry;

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

import java.util.UUID;
import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class InquiryIntegrationTest extends IsolatedPostgresIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void hostAndArtistCanExchangePrivateInquiryMessages() throws Exception {
        String hostToken = register("HOST");
        String artistToken = register("ARTIST");
        String profileId = createProfile(artistToken);

        MvcResult startResult = mockMvc.perform(post("/api/inquiries")
                        .header("Authorization", "Bearer " + hostToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"artistProfileId":"%s","firstMessage":"Are you available for a wedding?"}
                                """.formatted(profileId)))
                .andExpect(status().isOk())
                .andReturn();
        String conversationId = objectMapper.readTree(startResult.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/inquiries/{conversationId}/messages", conversationId)
                        .header("Authorization", "Bearer " + artistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"Yes, I can discuss the date.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body").value("Yes, I can discuss the date."));

        mockMvc.perform(get("/api/inquiries/{conversationId}/messages", conversationId)
                        .header("Authorization", "Bearer " + hostToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2));

        mockMvc.perform(get("/api/inquiries")
                        .header("Authorization", "Bearer " + artistToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void outsiderCannotReadOrSendInquiryMessage() throws Exception {
        String hostToken = register("HOST");
        String artistToken = register("ARTIST");
        String outsiderToken = register("HOST");
        String profileId = createProfile(artistToken);

        MvcResult startResult = mockMvc.perform(post("/api/inquiries")
                        .header("Authorization", "Bearer " + hostToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"artistProfileId":"%s","firstMessage":"Hello"}
                                """.formatted(profileId)))
                .andExpect(status().isOk())
                .andReturn();
        String conversationId = objectMapper.readTree(startResult.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(get("/api/inquiries/{conversationId}/messages", conversationId)
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CONVERSATION_NOT_FOUND"));

        mockMvc.perform(post("/api/inquiries/{conversationId}/messages", conversationId)
                        .header("Authorization", "Bearer " + outsiderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"Cannot join.\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CONVERSATION_NOT_FOUND"));
    }

    @Test
    void hostAndApplicantOpenTheSameApplicationConversation() throws Exception {
        String hostToken = register("HOST");
        String artistToken = register("ARTIST");
        String profileId = createProfile(artistToken);
        String gigId = createGig(hostToken);

        MvcResult applicationResult = mockMvc.perform(post("/api/gigs/{gigId}/applications", gigId)
                        .header("Authorization", "Bearer " + artistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quotedPricePaise\":450000,\"note\":\"Interested.\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String applicationId = objectMapper.readTree(applicationResult.getResponse().getContentAsString()).get("id").asText();

        MvcResult hostConversation = mockMvc.perform(post("/api/inquiries/applications/{applicationId}", applicationId)
                        .header("Authorization", "Bearer " + hostToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicationId").value(applicationId))
                .andExpect(jsonPath("$.artistProfileId").value(profileId))
                .andReturn();
        String conversationId = objectMapper.readTree(hostConversation.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/inquiries/applications/{applicationId}", applicationId)
                        .header("Authorization", "Bearer " + artistToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(conversationId));

        mockMvc.perform(get("/api/inquiries")
                        .header("Authorization", "Bearer " + artistToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1));
    }

    private String createGig(String hostToken) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/host/gigs")
                        .header("Authorization", "Bearer " + hostToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Application conversation gig",
                                  "eventType":"Wedding",
                                  "category":"Music",
                                  "eventDate":"%s",
                                  "city":"Bengaluru",
                                  "description":"A private celebration."
                                }
                                """.formatted(LocalDate.now().plusDays(30))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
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
                          "username":"inquiry_artist",
                                  "displayName":"Inquiry Artist",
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
