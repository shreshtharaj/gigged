package com.gigged.feed;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gigged.testsupport.IsolatedPostgresIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class FeedIntegrationTest extends IsolatedPostgresIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void mediaOnlyPostsAreAllowedButEmptyPostsAreRejected() throws Exception {
        String artistToken = register("ARTIST");
        MockMultipartFile post = new MockMultipartFile(
                "post",
                "",
                "application/json",
                "{\"type\":\"UPDATE\"}".getBytes(java.nio.charset.StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/feed/posts")
                        .file(post)
                        .header("Authorization", "Bearer " + artistToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("POST_CONTENT_REQUIRED")));

        ByteArrayOutputStream imageBytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), "png", imageBytes);
        MvcResult result = mockMvc.perform(multipart("/api/feed/posts")
                        .file(post)
                        .file(new MockMultipartFile("media", "post.png", "image/png", imageBytes.toByteArray()))
                        .header("Authorization", "Bearer " + artistToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", is("")))
                .andExpect(jsonPath("$.mediaUrl").isNotEmpty())
                .andReturn();

        String postId = objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
        mockMvc.perform(delete("/api/feed/posts/{postId}", postId)
                        .header("Authorization", "Bearer " + artistToken))
                .andExpect(status().isOk());
    }

    @Test
    void hostsCanPublishPublicEventsAndArtistsCanFollowThem() throws Exception {
        String hostToken = register("HOST");
        String artistToken = register("ARTIST");
        String eventDate = LocalDate.now().plusDays(14).toString();
        String postJson = """
                {"content":"Live music night at our new venue.","type":"EVENT","eventDate":"%s"}
                """.formatted(eventDate);

        MvcResult postResult = mockMvc.perform(multipart("/api/feed/posts")
                        .file(new MockMultipartFile("post", "", "application/json", postJson.getBytes(java.nio.charset.StandardCharsets.UTF_8)))
                        .header("Authorization", "Bearer " + hostToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type", is("EVENT")))
                .andExpect(jsonPath("$.eventDate", is(eventDate)))
                .andReturn();
        JsonNode post = objectMapper.readTree(postResult.getResponse().getContentAsString());
        String hostId = post.get("authorId").asText();

        mockMvc.perform(get("/api/feed/posts")
                        .header("Authorization", "Bearer " + artistToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(post.get("id").asText()));

        mockMvc.perform(post("/api/follows/{userId}", hostId)
                        .header("Authorization", "Bearer " + artistToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.following", is(true)));

        mockMvc.perform(get("/api/follows/summary")
                        .header("Authorization", "Bearer " + artistToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.followers", is(0)))
                .andExpect(jsonPath("$.following", is(1)));

        mockMvc.perform(get("/api/follows")
                        .header("Authorization", "Bearer " + artistToken)
                        .param("direction", "FOLLOWING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name", is("Feed HOST")))
                .andExpect(jsonPath("$.content[0].role", is("HOST")))
                .andExpect(jsonPath("$.content[0].email").doesNotExist())
                .andExpect(jsonPath("$.content[0].following", is(true)));

        mockMvc.perform(get("/api/follows/summary")
                        .header("Authorization", "Bearer " + hostToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.followers", is(1)))
                .andExpect(jsonPath("$.following", is(0)));

        mockMvc.perform(get("/api/follows")
                        .header("Authorization", "Bearer " + hostToken)
                        .param("direction", "FOLLOWERS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name", is("Feed ARTIST")))
                .andExpect(jsonPath("$.content[0].role", is("ARTIST")))
                .andExpect(jsonPath("$.content[0].following", is(false)));

        mockMvc.perform(get("/api/feed/posts")
                        .header("Authorization", "Bearer " + artistToken)
                        .param("followingOnly", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(post.get("id").asText()))
                .andExpect(jsonPath("$.content[0].following", is(true)));
    }

    private String register(String role) throws Exception {
        String email = "%s-%s@example.com".formatted(role.toLowerCase(), UUID.randomUUID());
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Feed %s","email":"%s","password":"gigged-pass-123","role":"%s"}
                                """.formatted(role, email, role)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }
}
