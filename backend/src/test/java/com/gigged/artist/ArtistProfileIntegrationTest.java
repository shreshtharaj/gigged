package com.gigged.artist;

import com.gigged.testsupport.IsolatedPostgresIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gigged.artist.model.ArtistProfile;
import com.gigged.artist.repository.ArtistProfileRepository;
import com.gigged.config.DemoDataInitializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "gigged.demo-data.enabled=true")
@AutoConfigureMockMvc
class ArtistProfileIntegrationTest extends IsolatedPostgresIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ArtistProfileRepository profileRepository;

    @Autowired
    private DemoDataInitializer demoDataInitializer;

    @Test
    void startupSeedsPublicCollaboratorsAndProfiles() {
        List<ArtistProfile> profiles = profileRepository.findAll();
        assertTrue(profiles.stream().anyMatch(profile ->
                profile.getDisplayName().equals("Mira Sen") && profile.isOpenToCollaboration()));
        assertTrue(profiles.stream().anyMatch(profile ->
                profile.getDisplayName().equals("The Paper Moons")
                        && profile.getBio().contains("looking for a drummer")));
    }

    @Test
    void runningDemoInitializerAgainDoesNotDuplicateSeedProfiles() {
        List<String> demoNames = List.of("Mira Sen", "Arjun Rao", "Kiran Bose", "Nritta Dance Studio", "The Paper Moons");
        long before = profileRepository.findAll().stream()
                .filter(profile -> demoNames.contains(profile.getDisplayName()))
                .count();

        demoDataInitializer.run(new DefaultApplicationArguments(new String[0]));

        long after = profileRepository.findAll().stream()
                .filter(profile -> demoNames.contains(profile.getDisplayName()))
                .count();
        assertEquals(5, before);
        assertEquals(before, after);
    }

    @Test
    void newlySavedProfilesArePublicImmediatelyButCollaboratorSearchHonorsOptIn() throws Exception {
        String city = "Testville-" + UUID.randomUUID().toString().substring(0, 8);
        String optedInToken = register("ARTIST");
        String optedOutToken = register("ARTIST");
        createProfile(optedInToken, profileJson("Opted In", city, true));
        createProfile(optedOutToken, profileJson("Opted Out", city, false));

        mockMvc.perform(get("/api/artists").param("city", city).param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", is(2)))
                .andExpect(jsonPath("$.content[0].email").doesNotExist());

        mockMvc.perform(get("/api/artists").param("city", city).param("username", "OPTED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", is(1)))
                .andExpect(jsonPath("$.content[0].displayName", is("Opted In")))
                .andExpect(jsonPath("$.content[0].username", is("opted_in")));

        mockMvc.perform(get("/api/artists")
                        .param("city", city)
                        .param("collaboratorsOnly", "true")
                        .param("instrument", "Voice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", is(1)))
                .andExpect(jsonPath("$.content[0].openToCollaboration", is(true)))
                .andExpect(jsonPath("$.content[0].rolesSeeking[0]", is("Guitar")));
    }

    @Test
    void profileWritesRequireArtistRoleAndPublicCatalogueDoesNotRequireLogin() throws Exception {
        mockMvc.perform(get("/api/artists")).andExpect(status().isOk());
        mockMvc.perform(get("/api/artists/me/profile")).andExpect(status().isUnauthorized());

        String hostToken = register("HOST");
        mockMvc.perform(put("/api/artists/me/profile")
                        .header("Authorization", "Bearer " + hostToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileJson("Not Artist", "Owners", true)))
                .andExpect(status().isForbidden());

        String artistToken = register("ARTIST");
        String city = "Owners-" + UUID.randomUUID().toString().substring(0, 8);
        MvcResult saved = createProfile(artistToken, profileJson("Owner Artist", city, true));
        JsonNode profile = objectMapper.readTree(saved.getResponse().getContentAsString());
        mockMvc.perform(get("/api/artists/{id}", profile.get("id").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName", is("Owner Artist")));
    }

    @Test
    void artistUsernamesAreUniqueRegardlessOfCase() throws Exception {
        String city = "Handles-" + UUID.randomUUID().toString().substring(0, 8);
        String firstToken = register("ARTIST");
        String secondToken = register("ARTIST");
        createProfile(firstToken, profileJson("First Artist", "shared_handle", city, true));

        mockMvc.perform(put("/api/artists/me/profile")
                        .header("Authorization", "Bearer " + secondToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileJson("Second Artist", "SHARED_HANDLE", city, true)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code", is("USERNAME_TAKEN")));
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

    private MvcResult createProfile(String token, String profileJson) throws Exception {
        return mockMvc.perform(put("/api/artists/me/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileJson))
                .andExpect(status().isOk())
                .andReturn();
    }

    private String profileJson(String displayName, String city, boolean openToCollaboration) {
        String username = displayName.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9._]+", "_");
        return profileJson(displayName, username, city, openToCollaboration);
    }

    private String profileJson(String displayName, String username, String city, boolean openToCollaboration) {
        return """
                {
                  "username":"%s",
                  "displayName":"%s",
                  "category":"Music",
                  "city":"%s",
                  "bio":"Performer available for live events.",
                  "startingPricePaise":850000,
                  "genres":["Jazz"],
                  "instruments":["Voice"],
                  "rolesSeeking":["Guitar"],
                  "preferredStyles":["Acoustic"],
                  "sampleLinks":["https://samples.example.com/demo"],
                  "availableDates":[],
                  "openToCollaboration":%s,
                  "collaborationCity":"%s",
                  "travelRadiusKm":35,
                  "collaborationNote":"Looking for a guitarist."
                }
                """.formatted(username, displayName, city, openToCollaboration, city);
    }
}
