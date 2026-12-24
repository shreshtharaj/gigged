package com.gigged.feed;

import com.gigged.common.error.ApiException;
import com.gigged.feed.service.FeedMediaStorageService;
import com.gigged.media.ObjectStorageService;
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
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FeedMediaStorageServiceTest {
    @TempDir
    Path tempDirectory;

    @Test
    void storesImagesAsNormalizedJpegAndAcceptsSupportedVideoSignatures() throws Exception {
        ByteArrayOutputStream imageBytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(24, 16, BufferedImage.TYPE_INT_ARGB), "png", imageBytes);
        Path publicMediaDirectory = tempDirectory.resolve("public");
        FeedMediaStorageService service = storageService();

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
        assertTrue(Files.exists(publicMediaDirectory.resolve(image.url().substring("/media/".length()))));
        assertTrue(Files.exists(publicMediaDirectory.resolve(video.url().substring("/media/".length()))));
        assertTrue(Files.exists(publicMediaDirectory.resolve(webm.url().substring("/media/".length()))));
    }

    @Test
    void rejectsSpoofedAndOversizedMedia() {
        FeedMediaStorageService service = storageService();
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

    @Test
    void storesStoryMediaOutsidePublicMediaAndDeletesIt() throws Exception {
        ByteArrayOutputStream imageBytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(24, 16, BufferedImage.TYPE_INT_RGB), "png", imageBytes);
        FeedMediaStorageService service = storageService();

        FeedMediaStorageService.StoredStoryMedia story = service.storeStory(new MockMultipartFile(
                "media", "story.png", "image/png", imageBytes.toByteArray()));
        Path storyPath = service.getStoryMediaPath(story.key());

        assertEquals("image/jpeg", story.contentType());
        assertTrue(storyPath.startsWith(tempDirectory.resolve("private")));
        assertTrue(Files.exists(storyPath));
        service.deleteStoryMedia(story.key());
        assertTrue(Files.notExists(storyPath));
    }

    @Test
    void storesFeedAndStoryMediaInConfiguredObjectStorage() throws Exception {
        ByteArrayOutputStream imageBytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(24, 16, BufferedImage.TYPE_INT_RGB), "png", imageBytes);
        ObjectStorageService objectStorage = mock(ObjectStorageService.class);
        when(objectStorage.isEnabled()).thenReturn(true);
        FeedMediaStorageService service = new FeedMediaStorageService(
                tempDirectory.resolve("public").toString(),
                tempDirectory.resolve("private").toString(),
                objectStorage
        );

        FeedMediaStorageService.StoredMedia post = service.store(new MockMultipartFile(
                "media", "post.png", "image/png", imageBytes.toByteArray()));
        FeedMediaStorageService.StoredStoryMedia story = service.storeStory(new MockMultipartFile(
                "media", "story.png", "image/png", imageBytes.toByteArray()));
        byte[] storyContent = new byte[]{1, 2, 3};
        when(objectStorage.get("stories/" + story.key()))
                .thenReturn(new ObjectStorageService.StoredObject(storyContent, "image/jpeg"));

        assertArrayEquals(storyContent, service.readStoryMedia(story.key()));
        service.delete(post.url());
        service.deleteStoryMedia(story.key());

        verify(objectStorage).put(eq("media/" + post.url().substring("/media/".length())), any(byte[].class), eq("image/jpeg"));
        verify(objectStorage).put(eq("stories/" + story.key()), any(byte[].class), eq("image/jpeg"));
        verify(objectStorage).delete("media/" + post.url().substring("/media/".length()));
        verify(objectStorage).delete("stories/" + story.key());
    }

    private FeedMediaStorageService storageService() {
        return new FeedMediaStorageService(
                tempDirectory.resolve("public").toString(),
                tempDirectory.resolve("private").toString()
        );
    }
}
