package com.gigged.media;

import com.gigged.common.error.ApiException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@ConditionalOnProperty(name = "gigged.storage.enabled", havingValue = "true")
public class BucketMediaController {
    private static final String MEDIA_FILE_PATTERN =
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}\\.(jpg|mp4|webm)";

    private final ObjectStorageService objectStorage;

    public BucketMediaController(ObjectStorageService objectStorage) {
        this.objectStorage = objectStorage;
    }

    @GetMapping("/media/{fileName}")
    public ResponseEntity<byte[]> media(@PathVariable String fileName) {
        if (!fileName.matches(MEDIA_FILE_PATTERN)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "MEDIA_NOT_FOUND", "Media was not found.");
        }
        ObjectStorageService.StoredObject media = objectStorage.get("media/" + fileName);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(media.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePublic())
                .body(media.content());
    }
}
