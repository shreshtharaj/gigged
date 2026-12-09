package com.gigged.feed;

import com.gigged.common.error.ApiException;
import com.gigged.feed.service.FeedMediaStorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FeedMediaStorageServiceTest {
    @TempDir
    Path tempDirectory;

    @Test
    void storesImagesAsNormalizedJpegAndAcceptsSupportedVideoSignatures() throws Exception {
        ByteArrayOutputStream imageBytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(24, 16, BufferedImage.TYPE_INT_ARGB), "png", imageBytes);
        FeedMediaStorageService service = new FeedMediaStorageService(tempDirectory.toString());

        FeedMediaStorageService.StoredMedia image = service.store(new MockMultipartFile(
                "media", "post.png", "image/png", imageBytes.toByteArray()));
        FeedMediaStorageService.StoredMedia video = service.store(new MockMultipartFile(
                "media", "clip.mp4", "video/mp4",
                new byte[]{0, 0, 0, 24, 'f', 't', 'y', 'p', 0, 0, 0, 0}));
        FeedMediaStorageService.StoredMedia webm = service.store(new MockMultipartFile(
                "media", "clip.webm", "video/webm",
                new byte[]{0x1a, 0x45, (byte) 0xdf, (byte) 0xa3, 0, 0, 0, 0}));

        assertEquals("image/jpeg", image.contentType());
        assertEquals("video/mp4", video.contentType());
        assertEquals("video/webm", webm.contentType());
        assertTrue(Files.exists(tempDirectory.resolve(image.url().substring("/media/".length()))));
        assertTrue(Files.exists(tempDirectory.resolve(video.url().substring("/media/".length()))));
        assertTrue(Files.exists(tempDirectory.resolve(webm.url().substring("/media/".length()))));
    }

    @Test
    void rejectsSpoofedAndOversizedMedia() {
        FeedMediaStorageService service = new FeedMediaStorageService(tempDirectory.toString());
        MockMultipartFile spoofedVideo = new MockMultipartFile(
                "media", "clip.mp4", "video/mp4", new byte[]{1, 2, 3, 4, 5, 6, 7, 8});
        MockMultipartFile oversizedVideo = new MockMultipartFile(
                "media", "clip.mp4", "video/mp4", new byte[25 * 1024 * 1024 + 1]);
        MockMultipartFile oversizedImage = new MockMultipartFile(
                "media", "post.png", "image/png", new byte[5 * 1024 * 1024 + 1]);

        assertThrows(ApiException.class, () -> service.store(spoofedVideo));
        assertThrows(ApiException.class, () -> service.store(oversizedVideo));
        assertThrows(ApiException.class, () -> service.store(oversizedImage));
    }
}
