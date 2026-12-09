package com.gigged.identity.profile;

import com.gigged.common.error.ApiException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileImageStorageServiceTest {
    @TempDir
    Path tempDirectory;

    @Test
    void initializesUploadDirectoryWhenServiceStarts() {
        Path uploadDirectory = tempDirectory.resolve("uploads");

        new ProfileImageStorageService(uploadDirectory.toString());

        assertTrue(Files.isDirectory(uploadDirectory));
    }

    @Test
    void storesValidPngAsNormalizedJpeg() throws Exception {
        UUID userId = UUID.randomUUID();
        ByteArrayOutputStream imageBytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(24, 16, BufferedImage.TYPE_INT_ARGB), "png", imageBytes);
        ProfileImageStorageService service = new ProfileImageStorageService(tempDirectory.toString());

        String imageUrl = service.store(userId, new MockMultipartFile(
                "file", "avatar.png", "image/png", imageBytes.toByteArray()));

        assertTrue(imageUrl.startsWith("/media/" + userId + ".jpg?v="));
        Path storedFile = tempDirectory.resolve(userId + ".jpg");
        assertTrue(Files.exists(storedFile));
        assertEquals(24, ImageIO.read(storedFile.toFile()).getWidth());
    }

    @Test
    void rejectsUnsupportedContentTypeAndOversizedImages() {
        ProfileImageStorageService service = new ProfileImageStorageService(tempDirectory.toString());
        UUID userId = UUID.randomUUID();
        MockMultipartFile unsupported = new MockMultipartFile(
                "file", "avatar.gif", "image/gif", new byte[]{1, 2, 3});
        MockMultipartFile oversized = new MockMultipartFile(
                "file", "avatar.png", "image/png", new byte[5 * 1024 * 1024 + 1]);

        assertThrows(ApiException.class, () -> service.store(userId, unsupported));
        assertThrows(ApiException.class, () -> service.store(userId, oversized));
    }
}
