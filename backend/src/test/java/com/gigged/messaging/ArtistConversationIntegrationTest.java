package com.gigged.messaging;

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

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ArtistConversationIntegrationTest extends IsolatedPostgresIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void artistsCanStartDirectPrivateConversationAndReuseThread() throws Exception {
        String city = "Music City " + UUID.randomUUID().toString().substring(0, 7);
        TestArtist singer = createArtist("Singer", city, true);
        TestArtist guitarist = createArtist("Guitarist", city, true);
        String outsiderToken = register("ARTIST");
        String hostToken = register("HOST");

        MvcResult started = mockMvc.perform(post("/api/artist-collaborations")
                        .header("Authorization", "Bearer " + singer.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(startRequest(guitarist.profileId(), "ONE_OFF_EVENT", "I need a guitarist for a jazz set.")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.participantDisplayName", is("Guitarist")))
                .andExpect(jsonPath("$.purpose", is("ONE_OFF_EVENT")))
                .andReturn();
        JsonNode firstConversation = objectMapper.readTree(started.getResponse().getContentAsString());
        String conversationId = firstConversation.get("id").asText();

        mockMvc.perform(get("/api/artist-collaborations/{id}/messages", conversationId)
                        .header("Authorization", "Bearer " + singer.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", is(1)))
                .andExpect(jsonPath("$.content[0].body", is("I need a guitarist for a jazz set.")));

        mockMvc.perform(get("/api/artist-collaborations/{id}/messages", conversationId)
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/artist-collaborations")
                        .header("Authorization", "Bearer " + hostToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(startRequest(guitarist.profileId(), "BAND_FORMATION", "Let's start a band.")))
                .andExpect(status().isForbidden());

        MvcResult reused = mockMvc.perform(post("/api/artist-collaborations")
                        .header("Authorization", "Bearer " + guitarist.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(startRequest(singer.profileId(), "BAND_FORMATION", "I'm interested.")))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode reusedConversation = objectMapper.readTree(reused.getResponse().getContentAsString());
        org.junit.jupiter.api.Assertions.assertEquals(conversationId, reusedConversation.get("id").asText());

        mockMvc.perform(get("/api/artist-collaborations")
                        .header("Authorization", "Bearer " + guitarist.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", is(1)))
                .andExpect(jsonPath("$.content[0].participantDisplayName", is("Singer")));
    }

    @Test
    void optedOutArtistsCannotReceiveNewCollaboratorThreadsButExistingThreadsRemainAccessible() throws Exception {
        String city = "Opt Out " + UUID.randomUUID().toString().substring(0, 7);
        TestArtist artistOne = createArtist("Artist One", city, true);
        TestArtist artistTwo = createArtist("Artist Two", city, true);
        String outsiderToken = register("ARTIST");

        MvcResult started = mockMvc.perform(post("/api/artist-collaborations")
                        .header("Authorization", "Bearer " + artistOne.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(startRequest(artistTwo.profileId(), "BAND_FORMATION", "Want to play together?")))
                .andExpect(status().isOk())
                .andReturn();
        String conversationId = objectMapper.readTree(started.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(put("/api/artists/me/profile")
                        .header("Authorization", "Bearer " + artistTwo.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileJson("Artist Two", city, false)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openToCollaboration", is(false)));

        mockMvc.perform(post("/api/artist-collaborations")
                        .header("Authorization", "Bearer " + outsiderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(startRequest(artistTwo.profileId(), "SHORT_NOTICE_FILL_IN", "Are you available?")))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/artist-collaborations/{id}/messages", conversationId)
                        .header("Authorization", "Bearer " + artistOne.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", is(1)));
    }

        private TestArtist createArtist(String name, String city, boolean openToCollaboration) throws Exception {
        String token = register("ARTIST");
        MvcResult saved = mockMvc.perform(put("/api/artists/me/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileJson(name, city, openToCollaboration)))
                .andExpect(status().isOk())
                .andReturn();
        String profileId = objectMapper.readTree(saved.getResponse().getContentAsString()).get("id").asText();
        return new TestArtist(token, profileId);
    }

    private String register(String role) throws Exception {
        String email = "%s-%s@example.com".formatted(role.toLowerCase(), UUID.randomUUID());
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"%s","email":"%s","password":"gigged-pass-123","role":"%s"}
                                """.formatted(role + " Test", email, role)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }

    private String startRequest(String profileId, String purpose, String message) {
        return """
                {
                  "recipientProfileId":"%s",
                  "purpose":"%s",
                  "firstMessage":"%s",
                  "roleSought":"Guitar",
                  "preferredStyle":"Jazz",
                  "city":"Test City"
                }
                """.formatted(profileId, purpose, message);
    }

    private String profileJson(String name, String city, boolean openToCollaboration) {
        String usernameBase = name.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9._]+", "_");
        String citySuffix = city.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]", "");
        citySuffix = citySuffix.substring(Math.max(0, citySuffix.length() - 7));
        String username = usernameBase + "_" + citySuffix;
        return """
                {
                  "username":"%s",
                  "displayName":"%s",
                  "category":"Music",
                  "city":"%s",
                  "bio":"Performer available for live events.",
                  "instruments":["Voice"],
                  "rolesSeeking":["Guitar"],
                  "preferredStyles":["Acoustic"],
                  "sampleLinks":["https://samples.example.com/demo"],
                  "availableDates":[],
                  "openToCollaboration":%s,
                  "collaborationCity":"%s",
                  "travelRadiusKm":35,
                  "collaborationNote":"Looking for bandmates."
                }
                """.formatted(username, name, city, openToCollaboration, city);
    }

    private record TestArtist(String token, String profileId) {
    }
}