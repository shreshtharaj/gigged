package com.gigged.media;

import com.gigged.common.error.ApiException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;

@Service
public class ObjectStorageService {
    private final S3Client s3Client;
    private final String bucket;

    @Autowired
    public ObjectStorageService(
            ObjectProvider<S3Client> s3ClientProvider,
            @Value("${gigged.storage.bucket:}") String bucket
    ) {
        this(s3ClientProvider.getIfAvailable(), bucket);
    }

    ObjectStorageService(S3Client s3Client, String bucket) {
        this.s3Client = s3Client;
        this.bucket = bucket;
    }

    public boolean isEnabled() {
        return s3Client != null && !bucket.isBlank();
    }

    public void put(String key, byte[] content, String contentType) {
        requireEnabled();
        try {
            s3Client.putObject(
                    PutObjectRequest.builder()
                            .bucket(bucket)
                            .key(validateKey(key))
                            .contentType(contentType)
                            .build(),
                    RequestBody.fromBytes(content)
            );
        } catch (SdkException exception) {
            throw storageFailure();
        }
    }

    public StoredObject get(String key) {
        requireEnabled();
        try (ResponseInputStream<GetObjectResponse> response = s3Client.getObject(
                GetObjectRequest.builder().bucket(bucket).key(validateKey(key)).build())) {
            return new StoredObject(response.readAllBytes(), response.response().contentType());
        } catch (S3Exception exception) {
            if (exception.statusCode() == 404) {
                throw new ApiException(HttpStatus.NOT_FOUND, "MEDIA_NOT_FOUND", "Media was not found.");
            }
            throw storageFailure();
        } catch (SdkException exception) {
            throw storageFailure();
        } catch (IOException exception) {
            throw storageFailure();
        }
    }

    public void delete(String key) {
        requireEnabled();
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder()
                    .bucket(bucket)
                    .key(validateKey(key))
                    .build());
        } catch (SdkException exception) {
            throw storageFailure();
        }
    }

    private void requireEnabled() {
        if (!isEnabled()) {
            throw new IllegalStateException("Object storage is not configured.");
        }
    }

    private static String validateKey(String key) {
        if (key == null || key.isBlank() || key.startsWith("/") || key.contains("..")) {
            throw new IllegalArgumentException("Invalid object-storage key.");
        }
        return key;
    }

    private static ApiException storageFailure() {
        return new ApiException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "OBJECT_STORAGE_FAILED",
                "Media storage is temporarily unavailable."
        );
    }

    public record StoredObject(byte[] content, String contentType) {
    }
}
