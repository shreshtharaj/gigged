package com.gigged.identity.profile;

import com.gigged.testsupport.IsolatedPostgresIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "gigged.media.directory=target/test-profile-media")
@AutoConfigureMockMvc
class UserProfileIntegrationTest extends IsolatedPostgresIntegrationTest {
    private static final Path MEDIA_DIRECTORY = Path.of("target", "test-profile-media");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private Path uploadedImage;

    @AfterEach
    void removeUploadedTestImage() throws Exception {
        if (uploadedImage != null) {
            Files.deleteIfExists(uploadedImage);
            Files.deleteIfExists(MEDIA_DIRECTORY);
        }
    }

    @Test
    void accountCanUpdateNameAndUploadPublicProfilePhoto() throws Exception {
        MvcResult registration = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Profile Owner","email":"profile-%s@example.com","password":"gigged-pass-123","role":"ARTIST"}
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode registered = objectMapper.readTree(registration.getResponse().getContentAsString());
        String token = registered.get("accessToken").asText();
        String userId = registered.get("user").get("id").asText();
        uploadedImage = MEDIA_DIRECTORY.resolve(userId + ".jpg").toAbsolutePath().normalize();

        mockMvc.perform(put("/api/me/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Updated Artist\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Updated Artist")));

        ByteArrayOutputStream imageBytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(20, 20, BufferedImage.TYPE_INT_RGB), "png", imageBytes);
        MockMultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png", imageBytes.toByteArray());
        MvcResult upload = mockMvc.perform(multipart("/api/me/profile/photo")
                        .file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileImageUrl").exists())
                .andReturn();

        String imageUrl = objectMapper.readTree(upload.getResponse().getContentAsString())
                .get("profileImageUrl").asText();
        assertNotNull(imageUrl);
        mockMvc.perform(get(imageUrl))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.IMAGE_JPEG));

        MvcResult artistProfile = mockMvc.perform(put("/api/artists/me/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                          "username":"updated_artist",
                                  "displayName":"Updated Artist",
                                  "category":"Music",
                                  "city":"Pune",
                                  "bio":"A profile photo integration test.",
                                  "genres":[],
                                  "instruments":[],
                                  "rolesSeeking":[],
                                  "preferredStyles":[],
                                  "sampleLinks":[],
                                  "availableDates":[],
                                  "openToCollaboration":false
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String profileId = objectMapper.readTree(artistProfile.getResponse().getContentAsString())
                .get("id").asText();
        mockMvc.perform(get("/api/artists/" + profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileImageUrl", is(imageUrl)));
    }
}
